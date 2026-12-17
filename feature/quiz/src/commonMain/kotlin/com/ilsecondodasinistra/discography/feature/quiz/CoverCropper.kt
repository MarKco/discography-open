package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.core.model.QuizQuestion
import kotlin.random.Random

/**
 * Picks the detail of a cover a question shows: the generator picks a random one, the platform's cropper looks at the pixels and prefers a
 * detail with something in it. Android implements it ([AndroidCoverCropper]); [NoCoverCropper] keeps the generator's detail.
 */
interface CoverCropper {
    suspend fun refine(question: QuizQuestion, random: Random): QuizQuestion
}

object NoCoverCropper : CoverCropper {
    override suspend fun refine(question: QuizQuestion, random: Random): QuizQuestion = question
}
