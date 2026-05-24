package com.rs.ecomerceapp.ui.viewmodels

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.rs.ecomerceapp.domain.model.Category
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.GetListingUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.UpdateListingUseCase
import com.rs.ecomerceapp.util.ImageManager
import com.rs.ecomerceapp.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditListingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val savedStateHandle = SavedStateHandle(mapOf("listingId" to "listing-1"))
    private val getListing: GetListingUseCase = mockk()
    private val updateListing: UpdateListingUseCase = mockk()
    private val syncNow: SyncNowUseCase = mockk()
    private val imageManager: ImageManager = mockk()

    private val sourceListing = fakeListing(
        id = "listing-1",
        title = "Old Chair",
        description = "Good condition",
        price = 250.0,
        sellerName = "Bob",
        location = "Delhi",
        category = "FURNITURE"
    )

    private fun buildVm(): EditListingViewModel {
        every { getListing("listing-1") } returns flowOf(sourceListing)
        return EditListingViewModel(savedStateHandle, getListing, updateListing, syncNow, imageManager)
    }

    // ── init / loading ────────────────────────────────────────────────────────

    @Test
    fun `init populates fields from loaded listing`() = runTest {
        val vm = buildVm()
        assertEquals("Old Chair", vm.uiState.value.title)
        assertEquals("Good condition", vm.uiState.value.description)
        assertEquals("250", vm.uiState.value.priceText)
        assertEquals("Bob", vm.uiState.value.sellerName)
        assertEquals("Delhi", vm.uiState.value.location)
        assertEquals(Category.FURNITURE, vm.uiState.value.category)
    }

    @Test
    fun `isLoading is false after listing is loaded`() = runTest {
        assertFalse(buildVm().uiState.value.isLoading)
    }

    @Test
    fun `isLoading stays true when listing flow never emits`() = runTest {
        every { getListing(any()) } returns MutableSharedFlow()
        val vm = EditListingViewModel(savedStateHandle, getListing, updateListing, syncNow, imageManager)
        assertTrue(vm.uiState.value.isLoading)
    }

    @Test
    fun `submit does nothing when originalListing not loaded`() = runTest {
        every { getListing(any()) } returns emptyFlow()
        val vm = EditListingViewModel(savedStateHandle, getListing, updateListing, syncNow, imageManager)
        vm.submit()
        coVerify(exactly = 0) { updateListing(any(), any()) }
    }

    // ── field change handlers ─────────────────────────────────────────────────

    @Test
    fun `onTitleChange updates title in uiState`() = runTest {
        val vm = buildVm()
        vm.onTitleChange("New Chair")
        assertEquals("New Chair", vm.uiState.value.title)
    }

    @Test
    fun `onDescriptionChange updates description in uiState`() = runTest {
        val vm = buildVm()
        vm.onDescriptionChange("Like new")
        assertEquals("Like new", vm.uiState.value.description)
    }

    @Test
    fun `onPriceChange updates priceText in uiState`() = runTest {
        val vm = buildVm()
        vm.onPriceChange("300.00")
        assertEquals("300.00", vm.uiState.value.priceText)
    }

    @Test
    fun `onCategoryChange updates category in uiState`() = runTest {
        val vm = buildVm()
        vm.onCategoryChange(Category.ELECTRONICS)
        assertEquals(Category.ELECTRONICS, vm.uiState.value.category)
    }

    @Test
    fun `onSellerNameChange updates sellerName in uiState`() = runTest {
        val vm = buildVm()
        vm.onSellerNameChange("Carol")
        assertEquals("Carol", vm.uiState.value.sellerName)
    }

    @Test
    fun `onLocationChange updates location in uiState`() = runTest {
        val vm = buildVm()
        vm.onLocationChange("Pune")
        assertEquals("Pune", vm.uiState.value.location)
    }

    // ── isValid ───────────────────────────────────────────────────────────────

    @Test
    fun `isValid true when all fields are populated after load`() = runTest {
        assertTrue(buildVm().uiState.value.isValid)
    }

    @Test
    fun `isValid false when title is cleared`() = runTest {
        val vm = buildVm()
        vm.onTitleChange("")
        assertFalse(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when price is non-numeric`() = runTest {
        val vm = buildVm()
        vm.onPriceChange("free")
        assertFalse(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when price is zero`() = runTest {
        val vm = buildVm()
        vm.onPriceChange("0")
        assertFalse(vm.uiState.value.isValid)
    }

    // ── submit ────────────────────────────────────────────────────────────────

    @Test
    fun `submit calls updateListing with sanitized title and description`() = runTest {
        coEvery { updateListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.onTitleChange("  Vintage Chair  ")
        vm.onDescriptionChange("<b>Great</b> condition")
        val captured = slot<Listing>()
        coEvery { updateListing(capture(captured), null) } returns Result.success(Unit)

        vm.submit()

        assertEquals("Vintage Chair", captured.captured.title)
        assertEquals("Great condition", captured.captured.description)
    }

    @Test
    fun `submit sets isSuccess true on success`() = runTest {
        coEvery { updateListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.submit()
        assertTrue(vm.uiState.value.isSuccess)
    }

    @Test
    fun `submit triggers sync on success`() = runTest {
        coEvery { updateListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.submit()
        coVerify { syncNow() }
    }

    @Test
    fun `submit sets errorMessage on failure`() = runTest {
        coEvery { updateListing(any(), any()) } returns Result.failure(RuntimeException("Save failed"))
        val vm = buildVm()
        vm.submit()
        assertEquals("Save failed", vm.uiState.value.errorMessage)
    }

    @Test
    fun `submit sets isSubmitting false after completion`() = runTest {
        coEvery { updateListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.submit()
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun `submit does nothing when form is invalid`() = runTest {
        val vm = buildVm()
        vm.onTitleChange("")
        vm.submit()
        coVerify(exactly = 0) { updateListing(any(), any()) }
    }

    @Test
    fun `submit preserves updated price in listing sent to use case`() = runTest {
        coEvery { syncNow() } returns Result.success(Unit)
        val captured = slot<Listing>()
        coEvery { updateListing(capture(captured), null) } returns Result.success(Unit)
        val vm = buildVm()
        vm.onPriceChange("500.00")

        vm.submit()

        assertEquals(500.0, captured.captured.price, 0.001)
    }

    // ── image handling ────────────────────────────────────────────────────────

    @Test
    fun `onImageSelected saves image and updates state on success`() = runTest {
        val vm = buildVm()
        val mockUri = mockk<Uri>()
        coEvery { imageManager.saveImage(mockUri) } returns Result.success("/full.jpg" to "/thumb.jpg")

        vm.onImageSelected(mockUri)

        assertEquals("/full.jpg", vm.uiState.value.newLocalImagePath)
        assertEquals("/thumb.jpg", vm.uiState.value.thumbnailPath)
        assertFalse(vm.uiState.value.isProcessingImage)
    }

    @Test
    fun `onImageSelected sets errorMessage on failure`() = runTest {
        val vm = buildVm()
        val mockUri = mockk<Uri>()
        coEvery { imageManager.saveImage(mockUri) } returns Result.failure(RuntimeException("IO error"))

        vm.onImageSelected(mockUri)

        assertNotNull(vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isProcessingImage)
    }

    @Test
    fun `onImageSelected with null uri does nothing`() = runTest {
        val vm = buildVm()
        val stateBefore = vm.uiState.value
        vm.onImageSelected(null)
        assertEquals(stateBefore, vm.uiState.value)
    }

    @Test
    fun `clearImage resets all image-related fields`() = runTest {
        val vm = buildVm()
        vm.clearImage()
        assertNull(vm.uiState.value.newImageUri)
        assertNull(vm.uiState.value.newLocalImagePath)
        assertNull(vm.uiState.value.thumbnailPath)
        assertNull(vm.uiState.value.existingLocalImagePath)
        assertNull(vm.uiState.value.existingImageUrl)
    }

    // ── dismissError ──────────────────────────────────────────────────────────

    @Test
    fun `dismissError clears errorMessage`() = runTest {
        coEvery { updateListing(any(), any()) } returns Result.failure(RuntimeException("err"))
        val vm = buildVm()
        vm.submit()
        assertNotNull(vm.uiState.value.errorMessage)
        vm.dismissError()
        assertNull(vm.uiState.value.errorMessage)
    }
}
