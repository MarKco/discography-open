package com.ilsecondodasinistra.discography.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import java.io.File
import java.util.Properties

/** The app's record, drawn once for the window / dock icon (the same look as the launcher icon: black vinyl, coral label). */
fun vinylIcon(size: Int = 256): BitmapPainter {
    val bitmap = ImageBitmap(size, size)
    val canvas = Canvas(bitmap)
    val c = size / 2f
    val paint = Paint().apply { isAntiAlias = true }
    paint.color = Color(0xFFF7EFE6)
    canvas.drawCircle(Offset(c, c), c, paint) // cream sleeve disc behind, like the launcher background
    paint.color = Color(0xFF16141A)
    canvas.drawCircle(Offset(c, c), c * 0.92f, paint)
    paint.style = PaintingStyle.Stroke
    paint.strokeWidth = size * 0.006f
    paint.color = Color(0x33FFFFFF)
    for (r in listOf(0.84f, 0.74f, 0.64f, 0.54f)) canvas.drawCircle(Offset(c, c), c * r, paint)
    paint.style = PaintingStyle.Fill
    paint.color = Color(0xFFFF6B4A)
    canvas.drawCircle(Offset(c, c), c * 0.34f, paint)
    paint.color = Color(0xFFF7EFE6)
    canvas.drawCircle(Offset(c, c), c * 0.05f, paint)
    return BitmapPainter(bitmap)
}

/** Where the window was when the app was closed (a small properties file next to the app's data), so it opens there again. */
class WindowMemory(dataDir: File) {
    private val file = File(dataDir, "window.properties")
    private val props = Properties().apply { runCatching { file.inputStream().use(::load) } }

    val size: DpSize = DpSize(
        (props.getProperty("width")?.toFloatOrNull() ?: 1200f).coerceAtLeast(MIN_WIDTH).dp,
        (props.getProperty("height")?.toFloatOrNull() ?: 850f).coerceAtLeast(MIN_HEIGHT).dp,
    )

    val position: WindowPosition = run {
        val x = props.getProperty("x")?.toFloatOrNull()
        val y = props.getProperty("y")?.toFloatOrNull()
        if (x != null && y != null) WindowPosition(x.dp, y.dp) else WindowPosition.PlatformDefault
    }

    fun save(size: DpSize, position: WindowPosition) {
        props.setProperty("width", size.width.value.toString())
        props.setProperty("height", size.height.value.toString())
        if (position.isSpecified) {
            props.setProperty("x", position.x.value.toString())
            props.setProperty("y", position.y.value.toString())
        }
        runCatching { file.parentFile?.mkdirs(); file.outputStream().use { props.store(it, null) } }
    }

    companion object {
        const val MIN_WIDTH = 800f
        const val MIN_HEIGHT = 600f
    }
}
