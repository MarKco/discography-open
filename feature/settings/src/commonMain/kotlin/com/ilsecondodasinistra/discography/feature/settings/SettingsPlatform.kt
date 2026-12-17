package com.ilsecondodasinistra.discography.feature.settings

import androidx.compose.runtime.Composable
import com.ilsecondodasinistra.discography.core.data.MarketRefresh
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow

/**
 * What the Settings screen asks of the platform (files the user picks, sharing, the system's notification settings, the app's version).
 * Android implements it with the content resolver and intents, the desktop with plain files. Bound by `androidSettingsModule()` / `jvmSettingsModule()`.
 */
interface SettingsPlatform {
    /** The version shown in "Informazioni", null when unknown. */
    val appVersion: String?

    /** The name of this device when the user hasn't given one (the phone model, the computer's name). */
    val deviceName: String

    /** Whether there is a way to hand the exported backup to another app (Android's share sheet). */
    val canShareBackup: Boolean

    /** The Discogs price refresh; null where it isn't offered. */
    val marketRefresh: MarketRefreshControl?

    /** Whether the app may post notifications right now (always false where there are none). */
    fun canNotify(): Boolean

    /** Opens the system's notification settings of this app; nothing where there are none. */
    fun openNotificationSettings()

    /** Keeps the access to the picked sync folder across restarts (Android's persistable permission). */
    fun keepFolderAccess(location: String)

    /** A readable name for a sync folder location. */
    fun folderLabel(location: String): String

    fun openInput(location: String): InputStream

    fun openOutput(location: String): OutputStream

    /** Writes the backup with [write] and offers it to other apps; false when that failed. */
    suspend fun shareBackup(fileName: String, title: String, write: suspend (OutputStream) -> Unit): Boolean

    /** Offers plain [text] to other apps (Android's share sheet); on the desktop it goes to the clipboard. False when that failed. */
    fun shareText(title: String, text: String): Boolean
}

interface MarketRefreshControl {
    fun start()
    fun observe(): Flow<MarketRefresh>
}

/** The system's folder picker; calls back with the location of the folder (an address on Android, a path on the desktop). */
@Composable
internal expect fun rememberFolderPicker(onPicked: (location: String) -> Unit): () -> Unit

/** "Save as" for the exported backup. */
@Composable
internal expect fun rememberBackupSavePicker(onPicked: (location: String) -> Unit): (suggestedName: String) -> Unit

/** "Open" for a backup to import. */
@Composable
internal expect fun rememberBackupOpenPicker(onPicked: (location: String) -> Unit): () -> Unit
