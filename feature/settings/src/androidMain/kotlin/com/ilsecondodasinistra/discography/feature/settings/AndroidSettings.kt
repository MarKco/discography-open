package com.ilsecondodasinistra.discography.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.ilsecondodasinistra.discography.core.data.MarketPricesWork
import com.ilsecondodasinistra.discography.core.data.MarketRefresh
import com.ilsecondodasinistra.discography.core.notifications.NowPlayingNotifier
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class AndroidSettingsPlatform(private val context: Context, private val notifier: NowPlayingNotifier) : SettingsPlatform {
    override val appVersion: String? = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    override val deviceName: String = Build.MODEL.orEmpty()
    override val canShareBackup: Boolean = true
    override val marketRefresh: MarketRefreshControl = object : MarketRefreshControl {
        override fun start() = MarketPricesWork.enqueue(context)
        override fun observe(): Flow<MarketRefresh> = MarketPricesWork.observe(context)
    }

    override fun canNotify(): Boolean = notifier.canNotify()

    override fun openNotificationSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** The system keeps the permission on the picked folder across restarts. */
    override fun keepFolderAccess(location: String) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(location.toUri(), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
    }

    /** "Sync/Discografia" for a picked tree: the path the system picker shows, without the volume prefix. */
    override fun folderLabel(location: String): String {
        val last = Uri.decode(location.toUri().lastPathSegment ?: location)
        return last.substringAfter(':').ifEmpty { last }
    }

    override fun openInput(location: String): InputStream = context.contentResolver.openInputStream(location.toUri()) ?: throw java.io.FileNotFoundException(location)

    override fun openOutput(location: String): OutputStream = context.contentResolver.openOutputStream(location.toUri(), "wt") ?: throw java.io.FileNotFoundException(location)

    override suspend fun shareBackup(fileName: String, title: String, write: suspend (OutputStream) -> Unit): Boolean = runCatching {
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, fileName)
            file.outputStream().use { write(it) }
            FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
        }
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    override fun shareText(title: String, text: String): Boolean = runCatching {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}

fun androidSettingsModule() = module {
    single<SettingsPlatform> { AndroidSettingsPlatform(androidContext(), get()) }
}

@Composable
internal actual fun rememberFolderPicker(onPicked: (String) -> Unit): () -> Unit {
    val picked = rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? -> uri?.let { picked.value(it.toString()) } }
    return { launcher.launch(null) }
}

@Composable
internal actual fun rememberBackupSavePicker(onPicked: (String) -> Unit): (String) -> Unit {
    val picked = rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri -> uri?.let { picked.value(it.toString()) } }
    return { name -> launcher.launch(name) }
}

@Composable
internal actual fun rememberBackupOpenPicker(onPicked: (String) -> Unit): () -> Unit {
    val picked = rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { picked.value(it.toString()) } }
    // The type is "any": the backup's extension isn't known to the system.
    return { launcher.launch(arrayOf("*/*")) }
}
