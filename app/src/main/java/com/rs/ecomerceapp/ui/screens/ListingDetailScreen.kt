package com.rs.ecomerceapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.rs.ecomerceapp.R
import com.rs.ecomerceapp.ui.viewmodels.ListingDetailViewModel
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.model.SyncStatus
import com.rs.ecomerceapp.ui.components.SyncStatusIcon
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    onBack: () -> Unit,
    onNavigateToEdit: (String) -> Unit = {},
    viewModel: ListingDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listing = uiState.listing

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(listing?.title ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    listing?.let {
                        IconButton(onClick = { onNavigateToEdit(it.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_listing))
                        }
                        IconButton(onClick = { viewModel.toggleFavorite(it.id, !it.isFavorited) }) {
                            Icon(
                                imageVector = if (it.isFavorited) Icons.Default.Favorite
                                              else Icons.Default.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_toggle_favorite),
                                tint = if (it.isFavorited) MaterialTheme.colorScheme.error
                                       else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize().padding(padding))
            listing != null -> ListingDetailContent(listing, padding)
            else -> NotFoundContent(padding)
        }
    }
}

@Composable
private fun NotFoundContent(padding: PaddingValues) {
    Box(
        Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center
    ) {
        Text(stringResource(R.string.msg_listing_not_found), color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun ListingDetailContent(listing: Listing, padding: PaddingValues) {
    val datePattern = stringResource(R.string.format_date)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
    ) {
        // ── Image ────────────────────────────────────────────────────────────
        val imageModel: Any? = when {
            listing.localImagePath != null -> File(listing.localImagePath)
            listing.imageUrl != null -> listing.imageUrl
            else -> null
        }

        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = listing.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimensionResource(R.dimen.detail_image_height))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimensionResource(R.dimen.detail_placeholder_height))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    listing.category.take(1),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ── Body ─────────────────────────────────────────────────────────────
        Column(
            modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.spacing_l), vertical = dimensionResource(R.dimen.spacing_m)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_m))
        ) {
            // Title + price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.format_price, listing.price),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Category + sync status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_s))
            ) {
                AssistChip(onClick = {}, label = { Text(listing.category) })
                if (listing.syncStatus != SyncStatus.SYNCED) {
                    SyncStatusIcon(listing.syncStatus)
                    Text(
                        text = listing.syncStatus.name.replace("_", " ").lowercase()
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            HorizontalDivider()

            // Description
            Text(
                text = stringResource(R.string.label_description),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = listing.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            // Seller info
            DetailRow(icon = Icons.Default.Person, label = stringResource(R.string.label_seller), value = listing.sellerName)
            DetailRow(icon = Icons.Default.LocationOn, label = stringResource(R.string.label_location), value = listing.location)
            DetailRow(
                icon = Icons.Default.Schedule,
                label = stringResource(R.string.label_listed),
                value = SimpleDateFormat(datePattern, Locale.getDefault())
                    .format(Date(listing.createdAt))
            )
        }
    }
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_detail_row))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(dimensionResource(R.dimen.icon_m)),
            tint = MaterialTheme.colorScheme.primary
        )
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}