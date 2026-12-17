package com.ilsecondodasinistra.discography.feature.quiz

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.ilsecondodasinistra.discography.core.model.CatalogImages
import com.ilsecondodasinistra.discography.core.model.QuizCrop
import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Picks the detail of a cover a question shows. The generator picks a random one, away from the edges; this looks at the pixels and prefers a detail with
 * something in it (not a black or white border, not a plain colour), choosing among the best few so the same cover doesn't always show the same detail.
 * When the image can't be read the generator's detail stays.
 */
class AndroidCoverCropper constructor(private val context: Context) : CoverCropper {

    override suspend fun refine(question: QuizQuestion, random: Random): QuizQuestion = withContext(Dispatchers.IO) {
        val item = question.prompt.firstOrNull { it.crop != null && it.cover != null } ?: return@withContext question
        val cover = item.cover ?: return@withContext question
        val crop = item.crop ?: return@withContext question
        val bitmap = decode(cover.path) ?: return@withContext question
        val best = runCatching { bestCrop(bitmap, crop.size, random) }.getOrNull() ?: return@withContext question
        question.copy(prompt = question.prompt.map { if (it === item) it.copy(crop = best) else it })
    }

    private fun decode(path: String): Bitmap? {
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        return runCatching {
            val file = CatalogImages.addedFile(path)
            if (file != null) BitmapFactory.decodeFile(file.absolutePath, options)
            else context.assets.open("catalog/$path").use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
    }

    /** The cover is shown as a centred square: fractions are of that square. */
    private fun bestCrop(bitmap: Bitmap, size: Float, random: Random): QuizCrop? {
        val side = minOf(bitmap.width, bitmap.height)
        val x0 = (bitmap.width - side) / 2
        val y0 = (bitmap.height - side) / 2
        val steps = generateSequence(0.12f) { it + 0.04f }.takeWhile { it <= 0.88f - size + 0.001f }.toList()
        if (steps.isEmpty()) return null
        val scored = steps.flatMap { left -> steps.map { top -> QuizCrop(left, top, size) } }.map { it to score(bitmap, it, x0, y0, side) }
        // The best few; the rest is a plain border or colour.
        return scored.sortedByDescending { it.second }.take(TOP).map { it.first }.randomOrNull(random)
    }

    /** Variation of the brightness inside the detail, less for a lot of black or white. */
    private fun score(bitmap: Bitmap, crop: QuizCrop, x0: Int, y0: Int, side: Int): Float {
        val values = ArrayList<Float>(GRID * GRID)
        var extreme = 0
        for (i in 0 until GRID) for (j in 0 until GRID) {
            val x = x0 + ((crop.left + crop.size * (i + 0.5f) / GRID) * side).toInt().coerceIn(0, side - 1)
            val y = y0 + ((crop.top + crop.size * (j + 0.5f) / GRID) * side).toInt().coerceIn(0, side - 1)
            val pixel = bitmap.getPixel(x, y)
            val luma = (0.299f * Color.red(pixel) + 0.587f * Color.green(pixel) + 0.114f * Color.blue(pixel)) / 255f
            values += luma
            if (luma < 0.06f || luma > 0.96f) extreme++
        }
        val mean = values.average().toFloat()
        val deviation = sqrt(values.map { (it - mean) * (it - mean) }.average()).toFloat()
        return deviation - 0.5f * extreme / values.size
    }

    private companion object {
        /** Samples per side of a detail. */
        const val GRID = 12
        const val TOP = 4
    }
}
