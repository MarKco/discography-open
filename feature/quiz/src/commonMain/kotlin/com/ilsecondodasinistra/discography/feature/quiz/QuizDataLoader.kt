package com.ilsecondodasinistra.discography.feature.quiz

import com.ilsecondodasinistra.discography.core.data.CollectionRepository
import com.ilsecondodasinistra.discography.core.data.LyricsRepository
import com.ilsecondodasinistra.discography.core.data.MarketRepository
import com.ilsecondodasinistra.discography.core.data.PurchaseRepository
import com.ilsecondodasinistra.discography.core.data.listening.ListeningRepository
import com.ilsecondodasinistra.discography.core.model.CopyMoney
import com.ilsecondodasinistra.discography.core.model.MediaCondition
import com.ilsecondodasinistra.discography.core.model.QuizData
import com.ilsecondodasinistra.discography.core.model.valueFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Reads the collection, the credits, the listens and the purchases into a [QuizData], as they are now. The questions are made from it, and so are
 * the sheets the answers open: each screen asks for it once and keeps it as long as it lives.
 */
class QuizDataLoader constructor(
    private val collection: CollectionRepository,
    private val listening: ListeningRepository,
    private val purchases: PurchaseRepository,
    private val market: MarketRepository,
    private val lyrics: LyricsRepository,
) {
    suspend fun load(): QuizData = withContext(Dispatchers.Default) {
        val summaries = collection.observeSummaries().first()
        val bought = purchases.observeAll().first()
        val prices = market.observeLatest().first()
        // What each copy cost and is worth, as the list's money sorts see it.
        val money = summaries.associate { r ->
            r.key to CopyMoney(bought[r.key], prices[r.releaseId]?.valueFor(MediaCondition.fromDiscogs(r.mediaCondition)))
        }
        QuizData(summaries, collection.separationLinks(), collection.observeFacts().first(), collection.bandMembers(), listening.observeListens().first(), money, lyrics = lyrics.allForQuiz(), releaseCountries = collection.observeReleaseCountries().first())
    }
}
