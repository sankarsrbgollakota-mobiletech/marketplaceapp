package com.rs.ecomerceapp.ui.viewmodels

import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.GetListingsUseCase
import com.rs.ecomerceapp.domain.usecase.GetPendingSyncCountUseCase
import com.rs.ecomerceapp.domain.usecase.RefreshListingsUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.ToggleFavoriteUseCase
import com.rs.ecomerceapp.util.MainDispatcherRule
import com.rs.ecomerceapp.util.NetworkMonitor
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ListingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getListings: GetListingsUseCase = mockk()
    private val getPendingSyncCount: GetPendingSyncCountUseCase = mockk()
    private val refreshListings: RefreshListingsUseCase = mockk()
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase = mockk()
    private val syncNow: SyncNowUseCase = mockk()
    private val networkMonitor: NetworkMonitor = mockk()

    private fun stubDefaults(
        listings: Flow<List<Listing>> = flowOf(emptyList()),
        networkStatus: Flow<Boolean> = flowOf(true),
        pendingCount: Flow<Int> = flowOf(0),
        refreshResult: Result<Unit> = Result.success(Unit)
    ) {
        every { getListings() } returns listings
        every { networkMonitor.networkStatus } returns networkStatus
        every { getPendingSyncCount() } returns pendingCount
        coEvery { refreshListings() } returns refreshResult
    }

    private fun buildVm() = ListingsViewModel(
        getListings, getPendingSyncCount, refreshListings,
        toggleFavoriteUseCase, syncNow, networkMonitor
    )

    // ── listings ──────────────────────────────────────────────────────────────

    @Test
    fun `empty listings flow results in empty uiState`() = runTest {
        stubDefaults()
        assertEquals(emptyList<Listing>(), buildVm().uiState.value.listings)
    }

    @Test
    fun `listings flow emission is reflected in uiState`() = runTest {
        val listing = fakeListing()
        stubDefaults(listings = flowOf(listOf(listing)))
        assertEquals(listOf(listing), buildVm().uiState.value.listings)
    }

    @Test
    fun `multiple listings are all shown in uiState`() = runTest {
        val listings = listOf(fakeListing(id = "a"), fakeListing(id = "b"), fakeListing(id = "c"))
        stubDefaults(listings = flowOf(listings))
        assertEquals(listings, buildVm().uiState.value.listings)
    }

    @Test
    fun `listings update when flow emits a new value`() = runTest {
        val listingsFlow = MutableSharedFlow<List<Listing>>(replay = 1)
        stubDefaults(listings = listingsFlow)
        val vm = buildVm()

        listingsFlow.emit(emptyList())
        assertEquals(emptyList<Listing>(), vm.uiState.value.listings)

        val updated = listOf(fakeListing())
        listingsFlow.emit(updated)
        assertEquals(updated, vm.uiState.value.listings)
    }

    // ── network ───────────────────────────────────────────────────────────────

    @Test
    fun `isOnline true when network status is online`() = runTest {
        stubDefaults(networkStatus = flowOf(true))
        assertTrue(buildVm().uiState.value.isOnline)
    }

    @Test
    fun `isOnline false when network status is offline`() = runTest {
        stubDefaults(networkStatus = flowOf(false))
        assertFalse(buildVm().uiState.value.isOnline)
    }

    @Test
    fun `isOnline updates when network changes`() = runTest {
        val networkFlow = MutableSharedFlow<Boolean>(replay = 1)
        stubDefaults(networkStatus = networkFlow)
        val vm = buildVm()

        networkFlow.emit(true)
        assertTrue(vm.uiState.value.isOnline)

        networkFlow.emit(false)
        assertFalse(vm.uiState.value.isOnline)
    }

    // ── pending sync count ────────────────────────────────────────────────────

    @Test
    fun `pendingSyncCount is populated from use case`() = runTest {
        stubDefaults(pendingCount = flowOf(7))
        assertEquals(7, buildVm().uiState.value.pendingSyncCount)
    }

    @Test
    fun `pendingSyncCount zero when no pending operations`() = runTest {
        stubDefaults(pendingCount = flowOf(0))
        assertEquals(0, buildVm().uiState.value.pendingSyncCount)
    }

    // ── refresh ───────────────────────────────────────────────────────────────

    @Test
    fun `refresh success sets isLoading false and no errorMessage`() = runTest {
        stubDefaults()
        val vm = buildVm()
        // init calls refresh(); call it again explicitly
        vm.refresh()
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `refresh failure sets errorMessage from exception`() = runTest {
        stubDefaults(refreshResult = Result.failure(RuntimeException("Server down")))
        val vm = buildVm()
        assertEquals("Server down", vm.uiState.value.errorMessage)
    }

    @Test
    fun `refresh failure leaves isLoading false`() = runTest {
        stubDefaults(refreshResult = Result.failure(RuntimeException("err")))
        assertFalse(buildVm().uiState.value.isLoading)
    }

    @Test
    fun `refresh called again after previous failure clears old error on success`() = runTest {
        coEvery { refreshListings() } returnsMany listOf(
            Result.failure(RuntimeException("first")),
            Result.success(Unit)
        )
        stubDefaults()
        coEvery { refreshListings() } returnsMany listOf(
            Result.failure(RuntimeException("first")),
            Result.success(Unit)
        )
        val vm = buildVm()
        assertNotNull(vm.uiState.value.errorMessage)
        vm.refresh()
        assertNull(vm.uiState.value.errorMessage)
    }

    // ── dismissError ──────────────────────────────────────────────────────────

    @Test
    fun `dismissError clears errorMessage`() = runTest {
        stubDefaults(refreshResult = Result.failure(RuntimeException("oops")))
        val vm = buildVm()
        assertNotNull(vm.uiState.value.errorMessage)
        vm.dismissError()
        assertNull(vm.uiState.value.errorMessage)
    }

    // ── toggleFavorite ────────────────────────────────────────────────────────

    @Test
    fun `toggleFavorite invokes use case with correct arguments`() = runTest {
        stubDefaults()
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("listing-42", true)

        coVerify { toggleFavoriteUseCase("listing-42", true) }
    }

    @Test
    fun `toggleFavorite triggers sync after toggling`() = runTest {
        stubDefaults()
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("id-1", false)

        coVerify { syncNow() }
    }

    @Test
    fun `toggleFavorite unfavorite passes isFavorited false`() = runTest {
        stubDefaults()
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("id-1", false)

        coVerify { toggleFavoriteUseCase("id-1", false) }
    }
}
