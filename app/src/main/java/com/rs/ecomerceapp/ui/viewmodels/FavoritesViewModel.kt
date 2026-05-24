package com.rs.ecomerceapp.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.GetFavoritesUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritesUiState(val favorites: List<Listing> = emptyList())

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val getFavorites: GetFavoritesUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val syncNow: SyncNowUseCase
) : ViewModel() {

    val uiState = getFavorites()
        .map { FavoritesUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())

    fun toggleFavorite(id: String, isFavorited: Boolean) {
        viewModelScope.launch {
            toggleFavoriteUseCase(id, isFavorited)
            syncNow()
        }
    }
}
