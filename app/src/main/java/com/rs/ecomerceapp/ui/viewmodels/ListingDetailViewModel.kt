package com.rs.ecomerceapp.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.GetListingUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListingDetailUiState(
    val listing: Listing? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class ListingDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getListing: GetListingUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val syncNow: SyncNowUseCase
) : ViewModel() {

    private val listingId: String = checkNotNull(savedStateHandle["listingId"])

    private val _uiState = MutableStateFlow(ListingDetailUiState())
    val uiState: StateFlow<ListingDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getListing(listingId).collect { listing ->
                _uiState.update { it.copy(listing = listing, isLoading = false) }
            }
        }
    }

    fun toggleFavorite(id: String, isFavorited: Boolean) {
        viewModelScope.launch {
            toggleFavoriteUseCase(id, isFavorited)
            syncNow()
        }
    }
}
