package com.ilsecondodasinistra.discography.core.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.palette.graphics.Palette
import coil3.Image
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap

@Composable
actual fun rememberUrlOpener(): (String) -> Unit {
    val context = LocalContext.current
    return { url ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
        }
    }
}

@Composable
actual fun rememberMessageShower(): (String) -> Unit {
    val context = LocalContext.current
    return { text -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() }
}

@Composable
actual fun rememberNotificationPermission(onAnswered: () -> Unit): NotificationPermission {
    val context = LocalContext.current
    val answered = rememberUpdatedState(onAnswered)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answered.value() }
    return remember(context, launcher) {
        object : NotificationPermission {
            // POST_NOTIFICATIONS exists from Android 13: before, there is nothing to ask.
            override val needed: Boolean
                get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

            override fun request() = launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
actual fun rememberMicrophonePermission(onAnswered: (granted: Boolean) -> Unit): MicrophonePermission {
    val context = LocalContext.current
    val answered = rememberUpdatedState(onAnswered)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answered.value(it) }
    return remember(context, launcher) {
        object : MicrophonePermission {
            override val needed: Boolean
                get() = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED

            override fun request() = launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

@Composable
actual fun rememberAppSettingsOpener(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        {
            val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }
}

internal actual fun Image.toCoverPixels(): CoverPixels {
    val bitmap = toBitmap()
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return CoverPixels(bitmap.width, bitmap.height, pixels)
}

internal actual fun Image.toCoverBitmap(): androidx.compose.ui.graphics.ImageBitmap = toBitmap().asImageBitmap()

/** The platform's own Palette, as before the move to Kotlin Multiplatform. */
internal actual fun CoverPixels.swatches(): Swatches {
    val bitmap = Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)
    val p = Palette.from(bitmap).generate()
    return Swatches(
        lightVibrant = p.lightVibrantSwatch?.rgb,
        vibrant = p.vibrantSwatch?.rgb,
        lightMuted = p.lightMutedSwatch?.rgb,
        dominant = p.dominantSwatch?.rgb,
        darkVibrant = p.darkVibrantSwatch?.rgb,
        darkMuted = p.darkMutedSwatch?.rgb,
    )
}

internal actual fun ImageRequest.Builder.withoutHardwareBitmap(): ImageRequest.Builder = allowHardware(false)

@Composable
actual fun KeepScreenOn(enabled: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
actual fun ImmersiveSystemBars(enabled: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view, enabled) {
        var context = view.context
        while (context is android.content.ContextWrapper && context !is android.app.Activity) context = context.baseContext
        val window = (context as? android.app.Activity)?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        if (enabled && controller != null) {
            // A swipe from the edge shows the bars for a moment, then they hide again.
            controller.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
    }
}

@Composable
actual fun rememberImageSharer(): ImageSharer {
    val context = LocalContext.current
    return remember(context) {
        object : ImageSharer {
            override val copiesToClipboard = false

            override fun share(png: ByteArray, fileName: String, text: String) {
                val dir = java.io.File(context.cacheDir, "shares").apply { mkdirs() }
                val file = java.io.File(dir, fileName).apply { writeBytes(png) }
                val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.shares", file)
                val send = Intent(Intent.ACTION_SEND)
                    .setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, text)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                try {
                    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: ActivityNotFoundException) {
                }
            }
        }
    }
}

actual fun androidx.compose.ui.graphics.ImageBitmap.toPngBytes(): ByteArray =
    java.io.ByteArrayOutputStream().also { asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
