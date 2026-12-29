package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import coil3.Image
import coil3.request.ImageRequest

/*
 * What the shared UI asks of the platform. Android implements these in `androidMain` (Intent, Toast, runtime permission, Bitmap, Palette),
 * the desktop in `jvmMain`.
 */

/** Opens an address in the default app (the browser, or the Spotify app on a phone that has it). */
@Composable
expect fun rememberUrlOpener(): (String) -> Unit

/** Shows a short message that goes away by itself (a Toast on Android). */
@Composable
expect fun rememberMessageShower(): (String) -> Unit

/** The permission to post the "now playing" notification, when the platform asks for one. */
interface NotificationPermission {
    /** True when the permission is needed and not granted yet. */
    val needed: Boolean

    /** Asks the user; the `onAnswered` given to [rememberNotificationPermission] runs when the dialog is gone. */
    fun request()
}

@Composable
expect fun rememberNotificationPermission(onAnswered: () -> Unit): NotificationPermission

/** The permission to use the microphone ("Riconosci il disco"), when the platform asks for one. */
interface MicrophonePermission {
    /** True when the permission is needed and not granted yet. */
    val needed: Boolean

    /** Asks the user; the `onAnswered` given to [rememberMicrophonePermission] runs with the answer when the dialog is gone. */
    fun request()
}

@Composable
expect fun rememberMicrophonePermission(onAnswered: (granted: Boolean) -> Unit): MicrophonePermission

/** Opens the system page where the app's permissions (the microphone) are changed. */
@Composable
expect fun rememberAppSettingsOpener(): () -> Unit

/** A decoded image as ARGB pixels (`0xAARRGGBB`), what the color analysis of covers works on. */
internal class CoverPixels(val width: Int, val height: Int, val argb: IntArray)

internal expect fun Image.toCoverPixels(): CoverPixels

/** The decoded image as something Compose can draw. */
internal expect fun Image.toCoverBitmap(): androidx.compose.ui.graphics.ImageBitmap

/** Android: a software bitmap, so its pixels can be read. Nothing to do elsewhere. */
internal expect fun ImageRequest.Builder.withoutHardwareBitmap(): ImageRequest.Builder

/** The swatches of a cover as `0xRRGGBB` colors (null = none found), the same names as Android's Palette. */
internal class Swatches(
    val lightVibrant: Int?,
    val vibrant: Int?,
    val lightMuted: Int?,
    val dominant: Int?,
    val darkVibrant: Int?,
    val darkMuted: Int?,
)

internal expect fun CoverPixels.swatches(): Swatches

/** A small LRU cache (the platform one, `android.util.LruCache`, is not on the desktop). */
internal class LruCache<K : Any, V : Any>(private val maxSize: Int) {
    private val map = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > maxSize
    }

    fun get(key: K): V? = synchronized(map) { map[key] }
    fun put(key: K, value: V) { synchronized(map) { map[key] = value } }
}

/** Hands a picture to the user: the system share sheet on a phone, the clipboard on the desktop. */
interface ImageSharer {
    /** True when [share] copies the picture to the clipboard instead of opening a share sheet (the button and the message say so). */
    val copiesToClipboard: Boolean

    /** [png] is the picture, [fileName] what it is called when it is sent as a file, [text] the words that go with it. */
    fun share(png: ByteArray, fileName: String, text: String)
}

@Composable
expect fun rememberImageSharer(): ImageSharer

/** The picture as a PNG file's bytes. */
expect fun androidx.compose.ui.graphics.ImageBitmap.toPngBytes(): ByteArray
