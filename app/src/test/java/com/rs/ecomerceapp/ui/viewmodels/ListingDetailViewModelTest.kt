package com.rs.ecomerceapp.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import com.rs.ecomerceapp.domain.usecase.GetListingUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.ToggleFavoriteUseCase
import com.rs.ecomerceapp.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ListingDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val savedStateHandle = SavedStateHandle(mapOf("listingId" to "listing-1"))
    private val getListing: GetListingUseCase = mockk()
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase = mockk()
    private val syncNow: SyncNowUseCase = mockk()

    private fun buildVm() = ListingDetailViewModel(
        savedStateHandle, getListing, toggleFavoriteUseCase, syncNow
    )

    // ── initial state ─────────────────────────────────────────────────────────

    @Test
    fun `initial isLoading is true before flow emits`() = runTest {
        val neverEmitting = MutableSharedFlow<com.rs.ecomerceapp.domain.model.Listing?>()
        every { getListing(any()) } returns neverEmitting
        assertTrue(buildVm().uiState.value.isLoading)
    }

    @Test
    fun `initial listing is null before flow emits`() = runTest {
        val neverEmitting = MutableSharedFlow<com.rs.ecomerceapp.domain.model.Listing?>()
        every { getListing(any()) } returns neverEmitting
        assertNull(buildVm().uiState.value.listing)
    }

    // ── listing loaded ────────────────────────────────────────────────────────

    @Test
    fun `listing is set in state when flow emits`() = runTest {
        val listing = fakeListing(id = "listing-1")
        every { getListing("listing-1") } returns flowOf(listing)
        assertEquals(listing, buildVm().uiState.value.listing)
    }

    @Test
    fun `isLoading is false after flow emits`() = runTest {
        every { getListing(any()) } returns flowOf(fakeListing())
        assertFalse(buildVm().uiState.value.isLoading)
    }

    @Test
    fun `listing is null when flow emits null`() = runTest {
        every { getListing(any()) } returns flowOf(null)
        val vm = buildVm()
        assertNull(vm.uiState.value.listing)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `getListing is called with the id from SavedStateHandle`() = runTest {
        every { getListing("listing-1") } returns flowOf(fakeListing())
        buildVm()
        // getListing("listing-1") was set up — if wrong id was used, mockk would throw
        assertEquals(fakeListing(), buildVm().uiState.value.listing)
    }

    @Test
    fun `state updates when flow emits a new value`() = runTest {
        val listingFlow = MutableSharedFlow<com.rs.ecomerceapp.domain.model.Listing?>(replay = 1)
        every { getListing(any()) } returns listingFlow
        val vm = buildVm()

        val first = fakeListing(id = "listing-1", title = "First Title")
        listingFlow.emit(first)
        assertEquals("First Title", vm.uiState.value.listing?.title)

        val updated = first.copy(title = "Updated Title")
        listingFlow.emit(updated)
        assertEquals("Updated Title", vm.uiState.value.listing?.title)
    }

    // ── toggleFavorite ────────────────────────────────────────────────────────

    @Test
    fun `toggleFavorite calls use case with correct arguments`() = runTest {
        every { getListing(any()) } returns flowOf(fakeListing())
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("listing-1", true)

        coVerify { toggleFavoriteUseCase("listing-1", true) }
    }

    @Test
    fun `toggleFavorite triggers sync after calling use case`() = runTest {
        every { getListing(any()) } returns flowOf(fakeListing())
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("listing-1", false)

        coVerify { syncNow() }
    }
}
