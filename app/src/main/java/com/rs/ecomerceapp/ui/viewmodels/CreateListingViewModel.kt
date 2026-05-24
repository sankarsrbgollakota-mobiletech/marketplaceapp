package com.rs.ecomerceapp.ui.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rs.ecomerceapp.domain.model.Category
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.CreateListingUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.util.ImageManager
import com.rs.ecomerceapp.util.InputValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateListingUiState(
    val title: String = "",
    val description: String = "",
    val priceText: String = "",
    val category: Category = Category.OTHER,
    val sellerName: String = "",
    val location: String = "",
    val selectedImageUri: Uri? = null,
    val localImagePath: String? = null,
    val thumbnailPath: String? = null,
    val isProcessingImage: Boolean = false,
    val isSubmitting: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
) {
    val isValid get() = InputValidator.isFormValid(title, description, priceText, sellerName, location)
    val titleError get() = if (title.isNotEmpty()) InputValidator.validateTitle(title) else null
    val priceError get() = if (priceText.isNotEmpty()) InputValidator.validatePrice(priceText) else null
}

@HiltViewModel
class CreateListingViewModel @Inject constructor(
    private val createListing: CreateListingUseCase,
    private val syncNow: SyncNowUseCase,
    private val imageManager: ImageManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateListingUiState())
    val uiState: StateFlow<CreateListingUiState> = _uiState.asStateFlow()

    fun onImageSelected(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessingImage = true) }
            imageManager.saveImage(uri)
                .onSuccess { (full, thumb) ->
                    _uiState.update {
                        it.copy(
                            selectedImageUri = uri,
                            localImagePath = full,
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

    fun clearImage() = _uiState.update { it.copy(selectedImageUri = null, localImagePath = null, thumbnailPath = null) }

    fun onTitleChange(v: String) = _uiState.update { it.copy(title = v) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v) }
    fun onPriceChange(v: String) = _uiState.update { it.copy(priceText = v) }
    fun onCategoryChange(v: Category) = _uiState.update { it.copy(category = v) }
    fun onSellerNameChange(v: String) = _uiState.update { it.copy(sellerName = v) }
    fun onLocationChange(v: String) = _uiState.update { it.copy(location = v) }

    fun submit() {
        val state = _uiState.value
        if (!state.isValid) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val listing = Listing(
                id = "",
                title = InputValidator.sanitize(state.title),
                description = InputValidator.sanitize(state.description),
                price = state.priceText.toDouble(),
                imageUrl = null,
                localImagePath = state.localImagePath,
                thumbnailPath = state.thumbnailPath,
                category = state.category.name,
                sellerName = InputValidator.sanitize(state.sellerName),
                location = InputValidator.sanitize(state.location)
            )
            createListing(listing, null)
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
