package com.rs.ecomerceapp.ui.viewmodels

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rs.ecomerceapp.domain.model.Category
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.GetListingUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.UpdateListingUseCase
import com.rs.ecomerceapp.util.ImageManager
import com.rs.ecomerceapp.util.InputValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditListingUiState(
    val title: String = "",
    val description: String = "",
    val priceText: String = "",
    val category: Category = Category.OTHER,
    val sellerName: String = "",
    val location: String = "",
    val existingImageUrl: String? = null,
    val existingLocalImagePath: String? = null,
    val thumbnailPath: String? = null,
    val newImageUri: Uri? = null,
    val newLocalImagePath: String? = null,
    val isProcessingImage: Boolean = false,
    val isSubmitting: Boolean = false,
    val isSuccess: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val isValid get() = InputValidator.isFormValid(title, description, priceText, sellerName, location)
}

@HiltViewModel
class EditListingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getListing: GetListingUseCase,
    private val updateListing: UpdateListingUseCase,
    private val syncNow: SyncNowUseCase,
    private val imageManager: ImageManager
) : ViewModel() {

    private val listingId: String = checkNotNull(savedStateHandle["listingId"])

    private val _uiState = MutableStateFlow(EditListingUiState())
    val uiState: StateFlow<EditListingUiState> = _uiState.asStateFlow()

    private var originalListing: Listing? = null

    init {
        viewModelScope.launch {
            getListing(listingId).firstOrNull()?.let { listing ->
                originalListing = listing
                _uiState.update {
                    it.copy(
                        title = listing.title,
                        description = listing.description,
                        priceText = listing.price.toBigDecimal().stripTrailingZeros().toPlainString(),
                        category = Category.fromString(listing.category),
                        sellerName = listing.sellerName,
                        location = listing.location,
                        existingImageUrl = listing.imageUrl,
                        existingLocalImagePath = listing.localImagePath,
                        thumbnailPath = listing.thumbnailPath,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onImageSelected(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingImage = true) }
            imageManager.saveImage(uri)
                .onSuccess { (full, thumb) ->
                    _uiState.update {
                        it.copy(
                            newImageUri = uri,
                            newLocalImagePath = full,
                            thumbnailPath = thumb,
                            isProcessingImage = false
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isProcessingImage = false, errorMessage = "Failed to process image") }
                }
        }
    }

    fun clearImage() = _uiState.update {
        it.copy(
            newImageUri = null,
            newLocalImagePath = null,
            thumbnailPath = null,
            existingLocalImagePath = null,
            existingImageUrl = null
        )
    }

    fun onTitleChange(v: String) = _uiState.update { it.copy(title = v) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v) }
    fun onPriceChange(v: String) = _uiState.update { it.copy(priceText = v) }
    fun onCategoryChange(v: Category) = _uiState.update { it.copy(category = v) }
    fun onSellerNameChange(v: String) = _uiState.update { it.copy(sellerName = v) }
    fun onLocationChange(v: String) = _uiState.update { it.copy(location = v) }

    fun submit() {
        val state = _uiState.value
        val original = originalListing ?: return
        if (!state.isValid) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val updated = original.copy(
                title = InputValidator.sanitize(state.title),
                description = InputValidator.sanitize(state.description),
                price = state.priceText.toDouble(),
                category = state.category.name,
                sellerName = InputValidator.sanitize(state.sellerName),
                location = InputValidator.sanitize(state.location),
                imageUrl = if (state.newLocalImagePath != null) null else state.existingImageUrl,
                localImagePath = state.newLocalImagePath ?: state.existingLocalImagePath,
                thumbnailPath = state.thumbnailPath
            )
            updateListing(updated, null)
                .onSuccess {
                    syncNow()
                    _uiState.update { it.copy(isSuccess = true) }
                }
                .onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            _uiState.update { it.copy(isSubmitting = false) }
        }
    }

    fun dismissError() = _uiState.update { it.copy(errorMessage = null) }
}
