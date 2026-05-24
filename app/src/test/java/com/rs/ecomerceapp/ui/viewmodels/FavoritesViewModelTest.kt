package com.rs.ecomerceapp.ui.viewmodels

import com.rs.ecomerceapp.domain.usecase.GetFavoritesUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.ToggleFavoriteUseCase
import com.rs.ecomerceapp.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FavoritesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getFavorites: GetFavoritesUseCase = mockk()
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase = mockk()
    private val syncNow: SyncNowUseCase = mockk()

    private fun buildVm() = FavoritesViewModel(getFavorites, toggleFavoriteUseCase, syncNow)

    // ── uiState ───────────────────────────────────────────────────────────────

    @Test
    fun `empty favorites flow results in empty favorites list`() = runTest {
        every { getFavorites() } returns flowOf(emptyList())
        val vm = buildVm()
        backgroundScope.launch { vm.uiState.collect {} }
        testScheduler.advanceUntilIdle()
        assertTrue(vm.uiState.value.favorites.isEmpty())
    }

    @Test
    fun `favorites from use case are reflected in state`() = runTest {
        val listing = fakeListing(isFavorited = true)
        every { getFavorites() } returns flowOf(listOf(listing))
        val vm = buildVm()
        backgroundScope.launch { vm.uiState.collect {} }
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(listing), vm.uiState.value.favorites)
    }

    @Test
    fun `multiple favorites are all present in state`() = runTest {
        val favorites = listOf(
            fakeListing(id = "a", isFavorited = true),
            fakeListing(id = "b", isFavorited = true)
        )
        every { getFavorites() } returns flowOf(favorites)
        val vm = buildVm()
        backgroundScope.launch { vm.uiState.collect {} }
        testScheduler.advanceUntilIdle()
        assertEquals(2, vm.uiState.value.favorites.size)
        assertEquals(favorites, vm.uiState.value.favorites)
    }

    @Test
    fun `initial state before subscription has empty favorites`() = runTest {
        every { getFavorites() } returns flowOf(listOf(fakeListing(isFavorited = true)))
        val vm = buildVm()
        // Do NOT subscribe — WhileSubscribed won't start upstream
        assertTrue(vm.uiState.value.favorites.isEmpty())
    }

    // ── toggleFavorite ────────────────────────────────────────────────────────

    @Test
    fun `toggleFavorite invokes use case with correct id and favorited status`() = runTest {
        every { getFavorites() } returns flowOf(emptyList())
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("listing-5", true)

        coVerify { toggleFavoriteUseCase("listing-5", true) }
    }

    @Test
    fun `toggleFavorite unfavorite passes isFavorited false`() = runTest {
        every { getFavorites() } returns flowOf(emptyList())
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("listing-5", false)

        coVerify { toggleFavoriteUseCase("listing-5", false) }
    }

    @Test
    fun `toggleFavorite triggers sync after calling use case`() = runTest {
        every { getFavorites() } returns flowOf(emptyList())
        coEvery { toggleFavoriteUseCase(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()

        vm.toggleFavorite("id-1", true)

        coVerify { syncNow() }
    }
}
