package com.ilsecondodasinistra.discography.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import javax.swing.JFileChooser
import kotlinx.coroutines.launch
import org.koin.dsl.module

/** Settings on the desktop: backups and the sync folder are plain files and folders; there are no notifications, no share sheet, no price refresh yet. */
class JvmSettingsPlatform(override val appVersion: String? = null) : SettingsPlatform {
    override val deviceName: String = System.getProperty("user.name").orEmpty().ifBlank { "Desktop" }
    override val canShareBackup: Boolean = false
    override val marketRefresh: MarketRefreshControl? = null

    override fun canNotify(): Boolean = false

    override fun openNotificationSettings() = Unit

    override fun keepFolderAccess(location: String) = Unit

    override fun folderLabel(location: String): String = location

    override fun openInput(location: String): InputStream = File(location).inputStream()

    override fun openOutput(location: String): OutputStream = File(location).outputStream()

    override suspend fun shareBackup(fileName: String, title: String, write: suspend (OutputStream) -> Unit): Boolean = false

    override fun shareText(title: String, text: String): Boolean = runCatching {
        java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(java.awt.datatransfer.StringSelection(text), null)
    }.isSuccess
}

fun jvmSettingsModule(appVersion: String? = null) = module {
    single<SettingsPlatform> { JvmSettingsPlatform(appVersion) }
}

private fun chooseFolder(): String? = JFileChooser().apply {
    fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
    dialogTitle = "Scegli la cartella"
}.let { if (it.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) it.selectedFile.absolutePath else null }

private fun chooseSaveFile(suggestedName: String): String? = JFileChooser().apply {
    selectedFile = File(suggestedName)
    dialogTitle = "Salva il backup"
}.let { if (it.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) it.selectedFile.absolutePath else null }

private fun chooseOpenFile(): String? = JFileChooser().apply {
    dialogTitle = "Scegli un backup"
}.let { if (it.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) it.selectedFile.absolutePath else null }

@Composable
internal actual fun rememberFolderPicker(onPicked: (String) -> Unit): () -> Unit {
    val picked = rememberUpdatedState(onPicked)
    val scope = rememberCoroutineScope()
    return { scope.launch { chooseFolder()?.let(picked.value) } }
}

@Composable
internal actual fun rememberBackupSavePicker(onPicked: (String) -> Unit): (String) -> Unit {
    val picked = rememberUpdatedState(onPicked)
    val scope = rememberCoroutineScope()
    return { name -> scope.launch { chooseSaveFile(name)?.let(picked.value) } }
}

@Composable
internal actual fun rememberBackupOpenPicker(onPicked: (String) -> Unit): () -> Unit {
    val picked = rememberUpdatedState(onPicked)
    val scope = rememberCoroutineScope()
    return { scope.launch { chooseOpenFile()?.let(picked.value) } }
}
