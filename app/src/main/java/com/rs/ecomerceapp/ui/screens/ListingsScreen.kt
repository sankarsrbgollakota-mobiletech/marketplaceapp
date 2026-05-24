package com.rs.ecomerceapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rs.ecomerceapp.R
import com.rs.ecomerceapp.ui.components.ListingCard
import com.rs.ecomerceapp.ui.components.OfflineBanner
import com.rs.ecomerceapp.ui.components.SyncBadge
import com.rs.ecomerceapp.ui.viewmodels.ListingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingsScreen(
    onNavigateToDetail: (String) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToCreate: () -> Unit,
    viewModel: ListingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_listings_title)) },
                actions = {
                    if (uiState.pendingSyncCount > 0) {
                        SyncBadge(uiState.pendingSyncCount)
                    }
                    IconButton(onClick = onNavigateToFavorites) {
                        Icon(Icons.Default.Favorite, stringResource(R.string.cd_favorites))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToCreate) {
                Icon(Icons.Default.Add, stringResource(R.string.cd_create_listing))
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {
            AnimatedVisibility(visible = !uiState.isOnline) { OfflineBanner() }

            PullToRefreshBox(
                isRefreshing = uiState.isLoading,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.listings.isEmpty() && !uiState.isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.ShoppingBag, null,
                                modifier = Modifier.size(dimensionResource(R.dimen.icon_hero)),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(Modifier.height(dimensionResource(R.dimen.spacing_l)))
                            Text(stringResource(R.string.msg_no_listings), color = MaterialTheme.colorScheme.outline)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(dimensionResource(R.dimen.spacing_l)),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_m)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.listings, key = { it.id }) { listing ->
                            ListingCard(
                                listing = listing,
                                onClick = { onNavigateToDetail(listing.id) },
                                onFavoriteToggle = {
                                    viewModel.toggleFavorite(listing.id, !listing.isFavorited)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}