package com.ilsecondodasinistra.discography.core.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupCodecTest {

    private val file = BackupFile(
        exportedAt = "2026-10-02T15:00:00Z",
        settings = BackupSettings(viewMode = "Grid", sortField = "Artist", sortAscending = true, listeningNotification = false),
        listens = listOf(
            BackupListen(
                releaseId = 42, instanceKey = "42-2", artist = "Archive", title = "Noise",
                startedAt = 1_790_000_000_000, endedAt = 1_790_002_000_000,
                listenedMs = 2_000_000, durationMs = 2_400_000, weight = 1f,
            ),
        ),
    )

    @Test
    fun `round trip keeps every field`() {
        assertEquals(file, BackupCodec.decode(BackupCodec.encode(file)))
    }

    @Test
    fun `unknown fields are ignored`() {
        val text = BackupCodec.encode(file).replaceFirst("{", "{\"future\": 1,")
        assertEquals(file, BackupCodec.decode(text))
    }

    @Test(expected = InvalidBackupException::class)
    fun `other json is rejected`() {
        BackupCodec.decode("""{"format": "something-else", "exportedAt": "x"}""")
    }

    @Test(expected = InvalidBackupException::class)
    fun `garbage is rejected`() {
        BackupCodec.decode("not json")
    }

    @Test(expected = InvalidBackupException::class)
    fun `invalid weight is rejected`() {
        BackupCodec.decode(BackupCodec.encode(file.copy(listens = file.listens.map { it.copy(weight = 0.3f) })))
    }

    @Test
    fun `prices with an impossible day are left out`() {
        val good = BackupMarket(releaseId = 42, date = "2026-10-01", lowestCents = 900)
        val bad = listOf("2026-13-45", "", "yesterday").map { good.copy(date = it) }
        assertEquals(listOf(good), BackupCodec.decode(BackupCodec.encode(file.copy(market = bad + good))).market)
    }

    @Test
    fun `version 1 files have no added records`() {
        val v1 = """{"format": "discography-listens", "version": 1, "exportedAt": "2026-10-02T15:00:00Z", "listens": []}"""
        val decoded = BackupCodec.decode(v1)
        assertEquals(1, decoded.version)
        assertEquals(emptyList<BackupAdded>(), decoded.added)
    }

    @Test
    fun `added records survive the round trip`() {
        val record = com.ilsecondodasinistra.discography.core.catalog.RecordDto(
            instanceKey = "249504", releaseId = 249504, title = "Never Gonna Give You Up", artistsDisplay = "Rick Astley",
            formatDisplay = "7\", 45 RPM, Single", catalogNumber = "PB 41447", labelDisplay = "RCA", folder = "Uncategorized",
            dateAdded = "2026-10-03 15:05:00",
        )
        val withAdded = file.copy(added = listOf(BackupAdded(record, addedAt = 1_790_000_000_000)))
        assertEquals(withAdded, BackupCodec.decode(BackupCodec.encode(withAdded)))
    }

    @Test
    fun `version 2 files have no removed records`() {
        val v2 = """{"format": "discography-listens", "version": 2, "exportedAt": "2026-10-02T15:00:00Z", "listens": [], "added": []}"""
        assertEquals(emptyList<BackupDeleted>(), BackupCodec.decode(v2).deleted)
    }

    @Test
    fun `removed records survive the round trip`() {
        val withDeleted = file.copy(deleted = listOf(BackupDeleted("42-2", 42, "2026-10-03 15:05:00", 1_790_000_000_000)))
        assertEquals(withDeleted, BackupCodec.decode(BackupCodec.encode(withDeleted)))
    }

    @Test
    fun `version 4 keeps purchases shops and the price history`() {
        val v4 = file.copy(
            version = 4,
            purchases = listOf(
                BackupPurchase("42-2", 42, "2020-01-01 10:00:00", "Purchased", "Dischi del Borgo", "2016-03", 700, listOf("Discount"), 1_790_000_000_000),
            ),
            shops = listOf("Dischi del Borgo", "Comet"),
            market = listOf(BackupMarket(42, "2026-10-05", mapOf("NM" to 24300, "VG" to 10080), 15000, 9)),
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(v4))
        assertEquals(v4, decoded)
        assertEquals(4, decoded.version)
    }

    @Test
    fun `version 5 keeps the wish-listening list`() {
        val v5 = file.copy(version = 5, wishlist = listOf(BackupWishlist(42, 1_790_000_000_000), BackupWishlist(7, 1_790_000_100_000)))
        val decoded = BackupCodec.decode(BackupCodec.encode(v5))
        assertEquals(v5, decoded)
        assertEquals(5, decoded.version)
    }

    @Test
    fun `version 6 keeps the quiz answers`() {
        val answer = BackupQuizAnswer(
            askedAt = 1_790_000_000_000, sessionStart = 1_789_999_000_000, chosen = 1,
            question = BackupQuizQuestion(
                type = "WhichFirst", variant = "earlier",
                options = listOf(
                    BackupQuizItem("Selling England By The Pound", "Genesis", BackupQuizCover("images/r/1/0.webp", "images/r/1/0_t.webp", 600, 600), "r:1-2", "1973-10-12"),
                    BackupQuizItem("Wish You Were Here", "Pink Floyd", null, "r:7", "1975-09-12"),
                ),
                correct = 0, difficulty = 2,
            ),
        )
        val v6 = file.copy(quiz = listOf(answer))
        val decoded = BackupCodec.decode(BackupCodec.encode(v6))
        assertEquals(v6, decoded)
        assertEquals(BackupFile.VERSION, decoded.version)
    }

    @Test
    fun `version 7 keeps the corrections to live`() {
        val v7 = file.copy(liveOverrides = listOf(BackupLiveOverride(5111362, "Partial", 1_790_000_000_000), BackupLiveOverride(7920307, "Live", 1_790_000_100_000)))
        val decoded = BackupCodec.decode(BackupCodec.encode(v7))
        assertEquals(v7, decoded)
        assertEquals(BackupFile.VERSION, decoded.version)
    }

    @Test
    fun `version 8 keeps the listening paths`() {
        val v8 = file.copy(paths = listOf(BackupPath(1_790_000_000_000, 1_790_000_100_000, "{\"scope\":\"People\"}", listOf(5, 9, 12), 1, true)))
        val decoded = BackupCodec.decode(BackupCodec.encode(v8))
        assertEquals(v8, decoded)
        assertEquals(emptyList<BackupPath>(), BackupCodec.decode("""{"format": "discography-listens", "version": 7, "exportedAt": "2026-10-02T15:00:00Z"}""").paths)
    }

    @Test
    fun `a version 6 file has no corrections to live`() {
        val v6 = """{"format": "discography-listens", "version": 6, "exportedAt": "2026-10-02T15:00:00Z", "listens": []}"""
        assertEquals(emptyList<BackupLiveOverride>(), BackupCodec.decode(v6).liveOverrides)
    }

    @Test
    fun `older files have no purchases`() {
        val v3 = """{"format": "discography-listens", "version": 3, "exportedAt": "2026-10-02T15:00:00Z", "listens": []}"""
        val decoded = BackupCodec.decode(v3)
        assertEquals(emptyList<BackupPurchase>(), decoded.purchases)
        assertEquals(emptyList<String>(), decoded.shops)
        assertEquals(emptyList<BackupMarket>(), decoded.market)
        assertEquals(emptyList<BackupWishlist>(), decoded.wishlist)
        assertEquals(emptyList<BackupQuizAnswer>(), decoded.quiz)
    }
}
