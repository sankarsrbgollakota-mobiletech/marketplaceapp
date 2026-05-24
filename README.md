# EcommerceApp

Offline-first Android marketplace app built with Jetpack Compose, Room, WorkManager, Hilt, and Coil.

---

## Architecture

```
ui/
  screens/   → 5 Compose screens (Listings, Favorites, CreateListing, ListingDetail, EditListing)
  viewmodels/→ 5 HiltViewModels — one per screen
  components/→ Shared composables (ListingCard, OfflineBanner, SyncBadge)
  navigation/→ MarketplaceNavGraph — type-safe routes via sealed Screen objects
domain/      → Pure Kotlin models, use cases, repository interface (no Android deps)
data/
  local/     → Room database (marketplace.db), ListingDao, SyncQueueDao, entities
  remote/    → DTOs + LocalJsonDataSource (seeded from res/raw/listings.json)
  repository/→ ListingRepositoryImpl — single source of truth, conflict resolution
  sync/      → SyncManager, SyncWorker, ImageUploadWorker
di/          → AppModule (Json, WorkManager), DatabaseModule (Room, DAOs),
               ImageLoaderModule (Coil), RepositoryModule (@Binds ListingRepositoryImpl)
util/        → ImageManager, NetworkMonitor, InputValidator
```

### Navigation routes

| Screen | Route | Entry point |
|--------|-------|-------------|
| Listings | `listings` | App start destination |
| Favorites | `favorites` | Toolbar action from Listings |
| Create Listing | `create_listing` | FAB on Listings |
| Listing Detail | `listing/{listingId}` | Tap a card |
| Edit Listing | `edit_listing/{listingId}` | TopAppBar action from Detail |

---

## Features

| Area | Implementation |
|------|----------------|
| Offline-first | Room as source of truth; all writes queue locally in `sync_queue` table before sync |
| Background sync | On network restore: `SyncManager` immediately drains the queue inline, then enqueues `ImageUploadWorker` via WorkManager for image uploads |
| Conflict resolution | Last-write-wins on `updatedAt`; PENDING_UPDATE older than remote version → CONFLICT status surfaced in the listing card |
| Dead-letter queue | `SyncQueueDao.getDeadLetters()` tracks ops with `retryCount > 5` |
| Camera / gallery | Three launchers: camera via FileProvider URI, Android 13+ photo picker, legacy `GET_CONTENT` fallback |
| Image pipeline | Sub-sampled decode (≤ 1 024 × 1 024) → 200 × 200 center-crop thumbnail at 75 % JPEG |
| Input validation | `InputValidator` — strips HTML tags, enforces length limits, validates price range |

---

## Performance: 200 Listings

This section explains every design decision that keeps the list fast and the heap stable when the database holds 200 records.

### 1 — LazyColumn: only visible items are composed

```kotlin
// ListingsScreen.kt  &  FavoritesScreen.kt
LazyColumn(...) {
    items(uiState.listings, key = { it.id }) { listing ->
        ListingCard(listing = listing, ...)
    }
}
```

`LazyColumn` creates and lays out only the items currently on-screen plus a small prefetch buffer (typically 3–5 cards beyond the visible area). On a standard phone screen, that is **~8–10 cards** active at any time, not 200.

The `key = { it.id }` lambda lets the Compose runtime **reuse** the existing `ListingCard` node when the list changes (e.g. a favorite toggle). Without the key, Compose discards and recreates every visible card on each state update, causing dropped frames.

### 2 — Compose stability: zero recomposition for unchanged cards

`Listing` is a `data class` with **all-`val` fields** of primitive or immutable types:

```kotlin
data class Listing(
    val id: String, val title: String, val description: String,
    val price: Double, val imageUrl: String?, val localImagePath: String?,
    val thumbnailPath: String?, val category: String,
    val sellerName: String, val location: String,
    val isFavorited: Boolean, val syncStatus: SyncStatus,  // enum
    val updatedAt: Long, val createdAt: Long
)
```

The Kotlin 2.x Compose compiler plugin infers this class as **stable** automatically (no `@Immutable` annotation required). When only one listing changes (e.g. a favorite toggle), Compose **skips recomposition** for every other `ListingCard` on screen. With 200 items and ~8 visible, at most 1 card recomposes per user action.

### 3 — Image loading: memory budget

Coil is configured in `ImageLoaderModule` with two explicit caches:

```kotlin
// ImageLoaderModule.kt
val memoryCacheBytes = (Runtime.getRuntime().maxMemory() * 0.25).toLong()

ImageLoader.Builder(context)
    .memoryCache { MemoryCache.Builder(context).maxSizeBytes(memoryCacheBytes.toInt()).build() }
    .diskCache { DiskCache.Builder()
        .directory(context.cacheDir.resolve("image_cache"))
        .maxSizeBytes(100L * 1024 * 1024)          // 100 MB disk cap
        .build() }
    .crossfade(true)
    .respectCacheHeaders(false)
    .build()
```

| Resource | Size / limit | Notes |
|----------|-------------|-------|
| Memory cache | 25 % of JVM max heap | Scales per device — ~64 MB on a 256 MB heap device |
| Disk cache | 100 MB cap | Shared across remote URLs and local files |
| Card image slot | 100 dp (`listing_card_image`) | 200 px at ×2 density, 300 px at ×3 |
| Thumbnail on disk | 200 × 200 px JPEG @ 75 % | ~8–12 KB per file; 200 files ≈ 2 MB total |
| Thumbnail in-memory (×2) | 200 × 200 × 4 B | 160 KB per bitmap (uncompressed ARGB\_8888) |
| 200 thumbnails worst-case | 200 × 160 KB = 32 MB | Fits in the ~64 MB memory cache budget |

Because `LazyColumn` only has ~8–10 cards on-screen, Coil only actively loads those images. The rest are evicted to disk cache via LRU. The 25 % heap cap prevents Coil from triggering GC pressure that would cause jank.

`ListingCard` resolves the cheapest available source:

```kotlin
// ListingCard.kt
val imageModel: Any? = when {
    listing.thumbnailPath != null -> File(listing.thumbnailPath)   // local 200px thumbnail
    listing.localImagePath != null -> File(listing.localImagePath) // full-res local file
    listing.imageUrl != null -> listing.imageUrl                   // remote URL
    else -> null
}
```

The thumbnail is always tried first; the remote URL is the last resort. This means most cards load from the local filesystem (no network round-trip).

### 4 — Image processing: off the main thread

`ImageManager.saveImage()` runs entirely on `Dispatchers.IO`:

```kotlin
// ImageManager.kt
suspend fun saveImage(sourceUri: Uri): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
    runCatching {
        // 1. Sub-sample: BitmapFactory.Options.inSampleSize limits decode to ≤ 1 024×1 024
        val bitmap = decodeSampledBitmap(destFile.absolutePath, 1024, 1024)
        // 2. Re-encode full-res at JPEG 85 % (saves ≈ 15 % space vs. raw)
        // 3. Center-crop to 200×200 thumbnail at JPEG 75 %
    }
}
```

`inSampleSize` is a power-of-two sub-sampling factor applied **during decode**, meaning the full camera image (often 4 000 × 3 000) never occupies heap at full resolution. Only the scaled version is materialized in memory.

No image processing ever touches `Dispatchers.Main`, so the UI thread stays free for 60 fps rendering.

### 5 — Data pipeline: no polling, no wasted emissions

```kotlin
// ListingRepositoryImpl.kt
override fun getListings(): Flow<List<Listing>> =
    listingDao.getAllListings()
        .map { it.map(ListingEntity::toDomain) }
        .distinctUntilChanged()        // ← skips re-render if list didn't change

override fun getPendingSyncCount(): Flow<Int> = listingDao.getPendingSyncCount()
// Room emits only when a write changes the result set (SQLite trigger-based)
```

Room's `Flow`-returning queries are **push-based** via SQLite write-ahead triggers. The app does no periodic polling. `distinctUntilChanged()` adds a second layer: if a sync cycle rewrites the same data, the ViewModel receives no update and the UI stays idle.

The `SharingStarted.WhileSubscribed(5_000)` strategy in `FavoritesViewModel` stops the upstream Room query 5 seconds after the last UI collector leaves (e.g. screen goes to background), releasing the SQLite cursor and the coroutine.

```kotlin
// FavoritesViewModel.kt
val uiState = getFavorites()
    .map { FavoritesUiState(it) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())
```

`collectAsStateWithLifecycle()` in every screen stops collection when the Activity/Fragment moves below the `STARTED` lifecycle state, preventing wasted CPU when the app is backgrounded.

### 6 — Network and sync: background, constrained, backoff

`SyncManager` runs on a dedicated `CoroutineScope(SupervisorJob() + Dispatchers.IO)`, so sync work never competes with the main thread:

```kotlin
// SyncManager.kt
private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

networkMonitor.networkStatus          // distinctUntilChanged() — one event per actual change
    .onEach { isConnected ->
        if (isConnected) {
            // Step 1: immediately drain sync queue inline
            scope.launch { repository.syncToRemote(); repository.refreshListings() }
            // Step 2: WorkManager handles image uploads (survives process death)
            workManager.enqueueUniqueWork(ImageUploadWorker.WORK_NAME, ...)
        }
    }
```

`NetworkMonitor` applies `distinctUntilChanged()` to the raw `ConnectivityManager` callbacks, so a noisy Wi-Fi handoff that triggers 10 callbacks fires exactly **one** sync cycle.

`SyncWorker` uses `setRequiredNetworkType(NetworkType.CONNECTED)` and exponential back-off, so it retries automatically on transient failures without hammering the server.

### 7 — Summary: what happens per frame during a 200-listing scroll

| Step | Where it runs | Cost |
|------|--------------|------|
| `LazyColumn` layout pass | Main thread | Only visible items (~8–10) |
| `ListingCard` recomposition | Main thread | Skipped for unchanged items (stable `Listing`) |
| Coil image load | IO thread → decoded bitmap posted to main | LRU cache hit after first scroll; negligible |
| Room `Flow` update | IO thread → coroutine dispatcher | Only on DB write, not per-frame |
| Sync (SyncWorker / SyncManager) | WorkManager / IO dispatcher | Background, never touches UI thread |

A mid-range device (Snapdragon 6xx, 4 GB RAM) scrolling 200 listings should sustain ≥ 60 fps with this configuration. Jank would indicate either a synchronous disk read on the main thread (not present here) or Coil running without the memory-cache configuration (verify `ImageLoaderModule` is injected, not the default singleton).

### Seeding 200 records for manual testing

Populate `app/src/main/res/raw/listings.json` with 200 objects matching the `ListingDto` shape before first launch. The app seeds the Room database from that file on fresh install. Alternatively, use the *Create Listing* screen repeatedly or insert rows directly via ADB:

```bash
adb shell "run-as com.rs.ecomerceapp sqlite3 databases/marketplace.db \
  'SELECT COUNT(*) FROM listings;'"
```

---

## Security

| Concern | Mitigation |
|---------|-----------|
| Input sanitization | `InputValidator.sanitize()` strips HTML tags before Room write — prevents stored-XSS if content is ever rendered in a WebView |
| Length limits | Title ≤ 100, description ≤ 1 000, price ≤ 10 M, seller name ≤ 60, location ≤ 100 chars |
| Camera URI scope | FileProvider with `android:exported="false"`; URI is granted only to the camera app via intent flags |
| Backup | `android:allowBackup="true"` is set; review `data_extraction_rules.xml` before production to exclude sensitive data from cloud backup |

---

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs on every push and pull request:

1. `./gradlew test` — all JVM unit tests (122 tests)
2. `./gradlew lint` — Android lint with `app/lint.xml` rules
3. `./gradlew assembleDebug` — verifies the APK builds clean

Artifacts: test HTML reports, lint HTML report, debug APK.

---

## Running Tests

```bash
./gradlew test                  # all unit tests
./gradlew testDebugUnitTest     # debug variant only
./gradlew lint                  # Android lint
```

| Test class | Tests | What it covers |
|------------|------:|----------------|
| `InputValidatorTest` | 18 | `sanitize`, `validateTitle`, `validateDescription`, `validatePrice`, `isFormValid` |
| `CreateListingUiStateTest` | 12 | `isValid` computed property, `titleError`, `priceError` inline helpers |
| `CreateListingViewModelTest` | 32 | Field changes, form validation, submit (success/failure/sanitization), image selection, clearImage, dismissError |
| `EditListingViewModelTest` | 26 | Init load from use case, field changes, isValid, submit, image handling, dismissError |
| `ListingsViewModelTest` | 17 | Listings flow, network status, pending sync count, refresh success/failure, toggleFavorite |
| `FavoritesViewModelTest` | 7 | `stateIn(WhileSubscribed)` upstream, toggleFavorite |
| `ListingDetailViewModelTest` | 9 | Loading states, listing flow updates, toggleFavorite |
