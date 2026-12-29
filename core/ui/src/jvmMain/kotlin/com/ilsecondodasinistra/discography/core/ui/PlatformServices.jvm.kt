package com.ilsecondodasinistra.discography.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import coil3.Image
import coil3.request.ImageRequest
import coil3.toBitmap
import java.awt.Desktop
import java.net.URI
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import kotlin.math.max
import kotlin.math.min

@Composable
actual fun rememberUrlOpener(): (String) -> Unit = { url ->
    runCatching { if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(URI(url)) }
}

/** Short messages of the shared screens ("Esportato"): the desktop window shows them in a snackbar (see `DesktopMessages.flow`). */
object DesktopMessages {
    val flow = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 16)

    fun show(text: String) {
        flow.tryEmit(text)
    }
}

@Composable
actual fun rememberMessageShower(): (String) -> Unit = DesktopMessages::show

@Composable
actual fun rememberNotificationPermission(onAnswered: () -> Unit): NotificationPermission = object : NotificationPermission {
    override val needed: Boolean = false
    override fun request() = onAnswered()
}

// The desktop has no permission to ask in the app: the system asks the first time the microphone is opened.
@Composable
actual fun rememberMicrophonePermission(onAnswered: (granted: Boolean) -> Unit): MicrophonePermission = object : MicrophonePermission {
    override val needed: Boolean = false
    override fun request() = onAnswered(true)
}

@Composable
actual fun rememberAppSettingsOpener(): () -> Unit = {
    // macOS: the Microphone page of Privacy & Security; elsewhere there is no single place to send the user to.
    if (System.getProperty("os.name").orEmpty().startsWith("Mac", ignoreCase = true)) {
        runCatching { ProcessBuilder("open", "x-apple.systempreferences:com.apple.preference.security?Privacy_Microphone").start() }
    }
}

internal actual fun Image.toCoverBitmap(): androidx.compose.ui.graphics.ImageBitmap = toBitmap().asComposeImageBitmap()

internal actual fun Image.toCoverPixels(): CoverPixels {
    val bitmap = toBitmap()
    val info = ImageInfo(bitmap.width, bitmap.height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL)
    val bytes = bitmap.readPixels(info, bitmap.width * 4) ?: return CoverPixels(0, 0, IntArray(0))
    val pixels = IntArray(bitmap.width * bitmap.height) { i ->
        val b = bytes[i * 4].toInt() and 0xFF
        val g = bytes[i * 4 + 1].toInt() and 0xFF
        val r = bytes[i * 4 + 2].toInt() and 0xFF
        val a = bytes[i * 4 + 3].toInt() and 0xFF
        (a shl 24) or (r shl 16) or (g shl 8) or b
    }
    return CoverPixels(bitmap.width, bitmap.height, pixels)
}

/**
 * A light stand-in for Android's Palette: colors counted in 4-bit buckets, each bucket classified like Palette does (vibrant = saturated,
 * muted = washed out, light/dark by lightness) and the most populated of every class wins.
 */
internal actual fun CoverPixels.swatches(): Swatches {
    class Bucket(var count: Int = 0, var r: Long = 0, var g: Long = 0, var b: Long = 0)
    val buckets = HashMap<Int, Bucket>()
    for (p in argb) {
        if ((p ushr 24) < 128) continue
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        val bucket = buckets.getOrPut(((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)) { Bucket() }
        bucket.count++; bucket.r += r; bucket.g += g; bucket.b += b
    }
    class Candidate(val rgb: Int, val count: Int, val saturation: Float, val lightness: Float)
    val candidates = buckets.values.map { bucket ->
        val r = (bucket.r / bucket.count).toInt()
        val g = (bucket.g / bucket.count).toInt()
        val b = (bucket.b / bucket.count).toInt()
        val hi = max(r, max(g, b)) / 255f
        val lo = min(r, min(g, b)) / 255f
        val lightness = (hi + lo) / 2f
        val saturation = if (hi == lo) 0f else (hi - lo) / (1f - kotlin.math.abs(2f * lightness - 1f)).coerceAtLeast(0.001f)
        Candidate((r shl 16) or (g shl 8) or b, bucket.count, saturation, lightness)
    }
    fun best(filter: (Candidate) -> Boolean) = candidates.filter(filter).maxByOrNull { it.count }?.rgb
    return Swatches(
        lightVibrant = best { it.saturation >= 0.35f && it.lightness in 0.55f..0.9f },
        vibrant = best { it.saturation >= 0.35f && it.lightness in 0.3f..0.7f },
        lightMuted = best { it.saturation < 0.4f && it.lightness in 0.55f..0.9f },
        dominant = candidates.maxByOrNull { it.count }?.rgb,
        darkVibrant = best { it.saturation >= 0.35f && it.lightness in 0.1f..0.45f },
        darkMuted = best { it.saturation < 0.4f && it.lightness in 0.1f..0.45f },
    )
}

internal actual fun ImageRequest.Builder.withoutHardwareBitmap(): ImageRequest.Builder = this

@Composable
actual fun KeepScreenOn(enabled: Boolean) = Unit

@Composable
actual fun ImmersiveSystemBars(enabled: Boolean) = Unit

@Composable
actual fun rememberImageSharer(): ImageSharer = DesktopImageSharer

/** No share sheet on the desktop: the picture goes to the clipboard, ready to be pasted into a chat or a mail. */
private object DesktopImageSharer : ImageSharer {
    override val copiesToClipboard = true

    override fun share(png: ByteArray, fileName: String, text: String) {
        val image = javax.imageio.ImageIO.read(java.io.ByteArrayInputStream(png)) ?: return
        val transferable = object : java.awt.datatransfer.Transferable {
            override fun getTransferDataFlavors() = arrayOf(java.awt.datatransfer.DataFlavor.imageFlavor)
            override fun isDataFlavorSupported(flavor: java.awt.datatransfer.DataFlavor) = flavor == java.awt.datatransfer.DataFlavor.imageFlavor
            override fun getTransferData(flavor: java.awt.datatransfer.DataFlavor): Any =
                if (isDataFlavorSupported(flavor)) image else throw java.awt.datatransfer.UnsupportedFlavorException(flavor)
        }
        runCatching { java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(transferable, null) }
    }
}

actual fun androidx.compose.ui.graphics.ImageBitmap.toPngBytes(): ByteArray =
    java.io.ByteArrayOutputStream().also { javax.imageio.ImageIO.write(toAwtImage(), "png", it) }.toByteArray()
