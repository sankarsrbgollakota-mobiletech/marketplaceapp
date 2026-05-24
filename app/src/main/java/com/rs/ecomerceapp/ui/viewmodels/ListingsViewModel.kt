package com.rs.ecomerceapp.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.usecase.GetListingsUseCase
import com.rs.ecomerceapp.domain.usecase.GetPendingSyncCountUseCase
import com.rs.ecomerceapp.domain.usecase.RefreshListingsUseCase
import com.rs.ecomerceapp.domain.usecase.SyncNowUseCase
import com.rs.ecomerceapp.domain.usecase.ToggleFavoriteUseCase
import com.rs.ecomerceapp.util.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListingsUiState(
    val listings: List<Listing> = emptyList(),
    val isLoading: Boolean = false,
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0,
    val errorMessage: String? = null
)

@HiltViewModel
class ListingsViewModel @Inject constructor(
    private val getListings: GetListingsUseCase,
    private val getPendingSyncCount: GetPendingSyncCountUseCase,
    private val refreshListings: RefreshListingsUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val syncNow: SyncNowUseCase,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow(ListingsUiState())
    val uiState: StateFlow<ListingsUiState> = _uiState.asStateFlow()

    init {
        observeListings()
        observeNetwork()
        observePendingSync()
        refresh()
    }

    private fun observeListings() {
        getListings()
            .onEach { listings -> _uiState.update { it.copy(listings = listings) } }
            .catch { _uiState.update { it.copy(errorMessage = "Failed to load listings") } }
            .launchIn(viewModelScope)
    }

    private fun observeNetwork() {
        networkMonitor.networkStatus
            .onEach { online -> _uiState.update { it.copy(isOnline = online) } }
            .catch { }
            .launchIn(viewModelScope)
    }

    private fun observePendingSync() {
        getPendingSyncCount()
            .onEach { count -> _uiState.update { it.copy(pendingSyncCount = count) } }
            .catch { }
            .launchIn(viewModelScope)
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            refreshListings().onFailure { e ->
                _uiState.update { it.copy(errorMessage = e.message) }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun toggleFavorite(id: String, isFavorited: Boolean) {
        viewModelScope.launch {
            toggleFavoriteUseCase(id, isFavorited)
            syncNow()
        }
    }

    fun dismissError() = _uiState.update { it.copy(errorMessage = null) }
}
