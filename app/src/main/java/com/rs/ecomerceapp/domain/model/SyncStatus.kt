package com.rs.ecomerceapp.domain.model

/**
 * Represents the sync lifecycle of a listing entity.
 *
 *  SYNCED           → entity matches the remote source; no action needed.
 *  PENDING_CREATE   → created offline; not yet pushed to remote.
 *  PENDING_UPDATE   → edited locally; remote has an older version.
 *  PENDING_IMAGE    → listing body synced but attached image still uploading.
 *  CONFLICT         → both local and remote changed; user-visible warning shown.
 */
enum class SyncStatus {
    SYNCED,
    PENDING_CREATE,
    PENDING_UPDATE,
    PENDING_IMAGE
}
