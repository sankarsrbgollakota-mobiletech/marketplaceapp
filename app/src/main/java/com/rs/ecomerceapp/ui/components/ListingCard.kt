package com.rs.ecomerceapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import com.rs.ecomerceapp.R
import com.rs.ecomerceapp.domain.model.Listing
import com.rs.ecomerceapp.domain.model.SyncStatus
import java.io.File

@Composable
fun ListingCard(
    listing: Listing,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {

            val imageModel: Any? = when {
                listing.thumbnailPath != null -> File(listing.thumbnailPath)
                listing.localImagePath != null -> File(listing.localImagePath)
                listing.imageUrl != null -> listing.imageUrl
                else -> null
            }

            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = listing.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(dimensionResource(R.dimen.listing_card_image))
                )
            } else {
                Surface(
                    modifier = Modifier.size(dimensionResource(R.dimen.listing_card_image)),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            listing.category.take(1),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).padding(dimensionResource(R.dimen.spacing_m))) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onFavoriteToggle,
                        modifier = Modifier.size(dimensionResource(R.dimen.icon_xl))
                    ) {
                        Icon(
                            imageVector = if (listing.isFavorited) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = if (listing.isFavorited) MaterialTheme.colorScheme.error
                                   else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(dimensionResource(R.dimen.icon_l))
                        )
                    }
                }

                Text(
                    stringResource(R.string.format_price, listing.price),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(dimensionResource(R.dimen.spacing_xs)))

                Text(
                    listing.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(dimensionResource(R.dimen.spacing_card_items)))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_card_items))
                ) {
                    AssistChip(
                        onClick = {},
                        label = { Text(listing.category, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(dimensionResource(R.dimen.listing_card_chip_height))
                    )
                    Text(
                        listing.location,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(Modifier.weight(1f))
                    SyncStatusIcon(listing.syncStatus)
                }
            }
        }
    }
}

@Composable
fun SyncStatusIcon(syncStatus: SyncStatus) {
    when (syncStatus) {
        SyncStatus.PENDING_CREATE, SyncStatus.PENDING_UPDATE ->
            Icon(
                Icons.Default.CloudUpload, stringResource(R.string.cd_pending_sync),
                modifier = Modifier.size(dimensionResource(R.dimen.icon_xs)),
                tint = MaterialTheme.colorScheme.tertiary
            )
        SyncStatus.PENDING_IMAGE ->
            Icon(
                Icons.Default.ImageSearch, stringResource(R.string.cd_image_uploading),
                modifier = Modifier.size(dimensionResource(R.dimen.icon_xs)),
                tint = MaterialTheme.colorScheme.tertiary
            )
        SyncStatus.SYNCED -> Unit
    }
}