package com.rs.ecomerceapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rs.ecomerceapp.data.sync.SyncManager
import com.rs.ecomerceapp.ui.navigation.MarketplaceNavGraph
import com.rs.ecomerceapp.ui.theme.EcomerceappTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject


@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var syncManager: SyncManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Start observing network changes for automatic sync
        syncManager.initialize()

        setContent {
            EcomerceappTheme {
                MarketplaceNavGraph()
            }
        }
    }
}
