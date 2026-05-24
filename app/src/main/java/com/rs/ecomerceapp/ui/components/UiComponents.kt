package com.rs.ecomerceapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.rs.ecomerceapp.R

@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = dimensionResource(R.dimen.spacing_l), vertical = dimensionResource(R.dimen.spacing_s)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_s))
    ) {
        Icon(
            Icons.Default.CloudOff, null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(dimensionResource(R.dimen.icon_s))
        )
        Text(
            stringResource(R.string.msg_offline_banner),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
fun SyncBadge(count: Int) {
    BadgedBox(badge = { Badge { Text(count.toString()) } }) {
        Icon(Icons.Default.CloudUpload, contentDescription = stringResource(R.string.cd_sync_pending, count))
    }
}