package com.rs.ecomerceapp.data.remote.api

import android.content.Context
import androidx.core.content.edit
import com.rs.ecomerceapp.R
import com.rs.ecomerceapp.data.remote.dto.ListingDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalJsonDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val remoteFile: File get() = File(context.filesDir, "listings_remote.json")

    init {
        clearOldDataOnFreshInstall()
    }

    fun getListings(): List<ListingDto> = runCatching {
        val remoteText = if (remoteFile.exists()) remoteFile.readText().trim() else ""
        if (remoteText.isNotEmpty() && remoteText != "[]") {
            // Remote JSON has data — use it exclusively, never fall back to raw
            json.parseToJsonElement(remoteText).jsonArray.mapNotNull { element ->
                runCatching { json.decodeFromJsonElement<ListingDto>(element) }.getOrNull()
            }
        } else {
            // Remote JSON is empty — seed once from the bundled raw asset
            val rawText = context.resources.openRawResource(R.raw.listings)
                .bufferedReader()
                .use { it.readText() }
            val listings = json.parseToJsonElement(rawText).jsonArray.mapNotNull { element ->
                runCatching { json.decodeFromJsonElement<ListingDto>(element) }.getOrNull()
            }
            // Persist seed data to remote JSON immediately so future launches use it
            if (listings.isNotEmpty()) {
                saveListings(listings)
            }
            listings
        }
    }.getOrElse { emptyList() }

    fun saveListings(listings: List<ListingDto>) = runCatching {
        remoteFile.writeText(json.encodeToString(listings))
    }

    private fun clearOldDataOnFreshInstall() {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val currentInstallTime = try {
            context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        } catch (_: Exception) { return }
        if (prefs.getLong("last_install_time", -1L) != currentInstallTime) {
            runCatching { remoteFile.writeText("[]") }
            prefs.edit {
                putLong("last_install_time", currentInstallTime)
                putBoolean("should_clear_db", true)
            }
        }
    }

    fun shouldClearDb(): Boolean =
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getBoolean("should_clear_db", false)

    fun markDbCleared() =
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .edit { putBoolean("should_clear_db", false) }
}
