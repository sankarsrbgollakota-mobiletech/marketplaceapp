package com.rs.ecomerceapp.ui.viewmodels

import android.net.Uri
import com.rs.ecomerceapp.domain.model.Category
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.CreateListingUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.util.ImageManager
import com.rs.ecomerceapp.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreateListingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val createListing: CreateListingUseCase = mockk()
    private val syncNow: SyncNowUseCase = mockk()
    private val imageManager: ImageManager = mockk()

    private fun buildVm() = CreateListingViewModel(createListing, syncNow, imageManager)

    private fun CreateListingViewModel.fillValidForm(
        title: String = "Vintage Chair",
        description: String = "Good condition",
        price: String = "150.00",
        sellerName: String = "Alice",
        location: String = "Mumbai"
    ) {
        onTitleChange(title)
        onDescriptionChange(description)
        onPriceChange(price)
        onSellerNameChange(sellerName)
        onLocationChange(location)
    }

    // ── initial state ─────────────────────────────────────────────────────────

    @Test
    fun `initial state has all fields empty`() = runTest {
        val state = buildVm().uiState.value
        assertEquals("", state.title)
        assertEquals("", state.description)
        assertEquals("", state.priceText)
        assertEquals("", state.sellerName)
        assertEquals("", state.location)
    }

    @Test
    fun `initial state is not valid`() = runTest {
        assertFalse(buildVm().uiState.value.isValid)
    }

    @Test
    fun `initial state has no error message`() = runTest {
        assertNull(buildVm().uiState.value.errorMessage)
    }

    @Test
    fun `initial state has default category OTHER`() = runTest {
        assertEquals(Category.OTHER, buildVm().uiState.value.category)
    }

    // ── field change handlers ─────────────────────────────────────────────────

    @Test
    fun `onTitleChange updates title in uiState`() = runTest {
        val vm = buildVm()
        vm.onTitleChange("Sofa")
        assertEquals("Sofa", vm.uiState.value.title)
    }

    @Test
    fun `onDescriptionChange updates description in uiState`() = runTest {
        val vm = buildVm()
        vm.onDescriptionChange("Barely used")
        assertEquals("Barely used", vm.uiState.value.description)
    }

    @Test
    fun `onPriceChange updates priceText in uiState`() = runTest {
        val vm = buildVm()
        vm.onPriceChange("99.99")
        assertEquals("99.99", vm.uiState.value.priceText)
    }

    @Test
    fun `onSellerNameChange updates sellerName in uiState`() = runTest {
        val vm = buildVm()
        vm.onSellerNameChange("Ravi")
        assertEquals("Ravi", vm.uiState.value.sellerName)
    }

    @Test
    fun `onLocationChange updates location in uiState`() = runTest {
        val vm = buildVm()
        vm.onLocationChange("Bangalore")
        assertEquals("Bangalore", vm.uiState.value.location)
    }

    @Test
    fun `onCategoryChange updates category in uiState`() = runTest {
        val vm = buildVm()
        vm.onCategoryChange(Category.ELECTRONICS)
        assertEquals(Category.ELECTRONICS, vm.uiState.value.category)
    }

    // ── isValid ───────────────────────────────────────────────────────────────

    @Test
    fun `isValid true when all required fields are filled correctly`() = runTest {
        val vm = buildVm()
        vm.fillValidForm()
        assertTrue(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when title is blank`() = runTest {
        val vm = buildVm()
        vm.fillValidForm(title = "")
        assertFalse(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when description is blank`() = runTest {
        val vm = buildVm()
        vm.fillValidForm(description = "")
        assertFalse(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when price is blank`() = runTest {
        val vm = buildVm()
        vm.fillValidForm(price = "")
        assertFalse(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when price is non-numeric`() = runTest {
        val vm = buildVm()
        vm.fillValidForm(price = "free")
        assertFalse(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when price is zero`() = runTest {
        val vm = buildVm()
        vm.fillValidForm(price = "0")
        assertFalse(vm.uiState.value.isValid)
    }

    @Test
    fun `isValid false when price is negative`() = runTest {
        val vm = buildVm()
        vm.fillValidForm(price = "-10")
        assertFalse(vm.uiState.value.isValid)
    }

    // ── submit ────────────────────────────────────────────────────────────────

    @Test
    fun `submit calls createListing on valid form`() = runTest {
        coEvery { createListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.fillValidForm()
        vm.submit()
        coVerify { createListing(any(), null) }
    }

    @Test
    fun `submit passes sanitized title to createListing`() = runTest {
        coEvery { syncNow() } returns Result.success(Unit)
        val captured = slot<Listing>()
        coEvery { createListing(capture(captured), null) } returns Result.success(Unit)
        val vm = buildVm()
        vm.fillValidForm(title = "  <b>Bold Chair</b>  ")
        vm.submit()
        assertEquals("Bold Chair", captured.captured.title)
    }

    @Test
    fun `submit passes sanitized description to createListing`() = runTest {
        coEvery { syncNow() } returns Result.success(Unit)
        val captured = slot<Listing>()
        coEvery { createListing(capture(captured), null) } returns Result.success(Unit)
        val vm = buildVm()
        vm.fillValidForm(description = "<script>alert('xss')</script>Nice item")
        vm.submit()
        assertEquals("alert('xss')Nice item", captured.captured.description)
    }

    @Test
    fun `submit passes correct price as double to createListing`() = runTest {
        coEvery { syncNow() } returns Result.success(Unit)
        val captured = slot<Listing>()
        coEvery { createListing(capture(captured), null) } returns Result.success(Unit)
        val vm = buildVm()
        vm.fillValidForm(price = "250.50")
        vm.submit()
        assertEquals(250.50, captured.captured.price, 0.001)
    }

    @Test
    fun `submit sets isSuccess true on success`() = runTest {
        coEvery { createListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.fillValidForm()
        vm.submit()
        assertTrue(vm.uiState.value.isSuccess)
    }

    @Test
    fun `submit triggers sync on success`() = runTest {
        coEvery { createListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.fillValidForm()
        vm.submit()
        coVerify { syncNow() }
    }

    @Test
    fun `submit sets errorMessage on failure`() = runTest {
        coEvery { createListing(any(), any()) } returns Result.failure(RuntimeException("DB error"))
        val vm = buildVm()
        vm.fillValidForm()
        vm.submit()
        assertEquals("DB error", vm.uiState.value.errorMessage)
    }

    @Test
    fun `submit does not call createListing when form is invalid`() = runTest {
        val vm = buildVm()
        vm.submit() // form is empty → invalid
        coVerify(exactly = 0) { createListing(any(), any()) }
    }

    @Test
    fun `submit sets isSubmitting false after completion`() = runTest {
        coEvery { createListing(any(), any()) } returns Result.success(Unit)
        coEvery { syncNow() } returns Result.success(Unit)
        val vm = buildVm()
        vm.fillValidForm()
        vm.submit()
        assertFalse(vm.uiState.value.isSubmitting)
    }

    @Test
    fun `sync is not called when createListing fails`() = runTest {
        coEvery { createListing(any(), any()) } returns Result.failure(RuntimeException("err"))
        val vm = buildVm()
        vm.fillValidForm()
        vm.submit()
        coVerify(exactly = 0) { syncNow() }
    }

    // ── image handling ────────────────────────────────────────────────────────

    @Test
    fun `onImageSelected saves image and updates state on success`() = runTest {
        val vm = buildVm()
        val mockUri = mockk<Uri>()
        coEvery { imageManager.saveImage(mockUri) } returns Result.success("/full.jpg" to "/thumb.jpg")

        vm.onImageSelected(mockUri)

        assertEquals("/full.jpg", vm.uiState.value.localImagePath)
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
    fun `clearImage resets all image fields to null`() = runTest {
        val vm = buildVm()
        val mockUri = mockk<Uri>()
        coEvery { imageManager.saveImage(mockUri) } returns Result.success("/full.jpg" to "/thumb.jpg")
        vm.onImageSelected(mockUri)

        vm.clearImage()

        assertNull(vm.uiState.value.selectedImageUri)
        assertNull(vm.uiState.value.localImagePath)
        assertNull(vm.uiState.value.thumbnailPath)
    }

    // ── dismissError ──────────────────────────────────────────────────────────

    @Test
    fun `dismissError clears errorMessage`() = runTest {
        coEvery { createListing(any(), any()) } returns Result.failure(RuntimeException("err"))
        val vm = buildVm()
        vm.fillValidForm()
        vm.submit()
        assertNotNull(vm.uiState.value.errorMessage)
        vm.dismissError()
        assertNull(vm.uiState.value.errorMessage)
    }
}
