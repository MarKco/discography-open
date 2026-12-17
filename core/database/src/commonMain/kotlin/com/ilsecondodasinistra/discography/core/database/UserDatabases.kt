package com.ilsecondodasinistra.discography.core.database

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

const val LISTENING_DB = "listening.db"
const val ADDED_DB = "added.db"
const val LASTFM_DB = "lastfm.db"

/** Records imported from a backup wait for their images. */
private val USER_CATALOG_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE added_records ADD COLUMN imagesPending INTEGER NOT NULL DEFAULT 0")
    }
}

/** Records of the bundled catalog the user removed. */
private val USER_CATALOG_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `deleted_records` (`key` TEXT NOT NULL, `releaseId` INTEGER NOT NULL, " +
                "`dateAdded` TEXT NOT NULL, `deletedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))",
        )
    }
}

/** Removed records keep what the "Ripristina" list needs to show them. */
private val USER_CATALOG_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE deleted_records ADD COLUMN title TEXT NOT NULL DEFAULT ''")
        connection.execSQL("ALTER TABLE deleted_records ADD COLUMN artist TEXT NOT NULL DEFAULT ''")
        connection.execSQL("ALTER TABLE deleted_records ADD COLUMN coverThumbPath TEXT")
    }
}

/** Shops and purchases (where, when and for how much each copy was bought). */
private val USER_CATALOG_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `shops` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL COLLATE NOCASE)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_shops_name` ON `shops` (`name`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `purchases` (`key` TEXT NOT NULL, `releaseId` INTEGER NOT NULL, `dateAdded` TEXT NOT NULL, " +
                "`kind` TEXT NOT NULL, `shopId` INTEGER, `date` TEXT, `priceCents` INTEGER, `review` TEXT NOT NULL DEFAULT '', " +
                "PRIMARY KEY(`key`), FOREIGN KEY(`shopId`) REFERENCES `shops`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)",
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_purchases_shopId` ON `purchases` (`shopId`)")
    }
}

/** Discogs price history (one snapshot per release and refresh). */
private val USER_CATALOG_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `market_snapshots` (`releaseId` INTEGER NOT NULL, `takenAt` TEXT NOT NULL, " +
                "`pricesJson` TEXT NOT NULL, `lowestCents` INTEGER, `forSale` INTEGER, PRIMARY KEY(`releaseId`, `takenAt`))",
        )
    }
}

/** When a purchase was last edited (a backup merge keeps the newer one). */
private val USER_CATALOG_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE purchases ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
    }
}

/** Releases the user wants to listen to (Wish-listening). */
private val USER_CATALOG_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `wishlist` (`releaseId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`releaseId`))")
    }
}

/** The quiz: every question answered, with what was picked. */
private val USER_CATALOG_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `quiz_answers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `askedAt` INTEGER NOT NULL, " +
                "`sessionStart` INTEGER NOT NULL, `type` TEXT NOT NULL, `questionKey` TEXT NOT NULL, `questionJson` TEXT NOT NULL, " +
                "`chosen` INTEGER NOT NULL, `correct` INTEGER NOT NULL)",
        )
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_quiz_answers_askedAt` ON `quiz_answers` (`askedAt`)")
    }
}

/** The folder sync: what it knew about every entity at its last round. */
private val USER_CATALOG_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `sync_state` (`kind` TEXT NOT NULL, `id` TEXT NOT NULL, `hash` TEXT NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`kind`, `id`))",
        )
    }
}

/** A person's say on whether a release is a live recording (wins over the catalog). */
private val USER_CATALOG_10_11 = object : Migration(10, 11) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `live_overrides` (`releaseId` INTEGER NOT NULL, `state` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`releaseId`))")
    }
}

/** Lyrics and notes downloaded for the releases added from the app. */
private val USER_CATALOG_11_12 = object : Migration(11, 12) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `added_song_texts` (`releaseId` INTEGER NOT NULL, `lyricsJson` TEXT NOT NULL, `notesJson` TEXT NOT NULL, " +
                "`lyricsChecked` INTEGER NOT NULL, `notesChecked` INTEGER NOT NULL, PRIMARY KEY(`releaseId`))",
        )
    }
}

/** Translations found for the releases added from the app. */
private val USER_CATALOG_12_13 = object : Migration(12, 13) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `added_song_texts` ADD COLUMN `translationsJson` TEXT NOT NULL DEFAULT '{}'")
        connection.execSQL("ALTER TABLE `added_song_texts` ADD COLUMN `translationsChecked` INTEGER NOT NULL DEFAULT 0")
    }
}

/** Listening paths ("Percorsi"). */
private val USER_CATALOG_13_14 = object : Migration(13, 14) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `listening_paths` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                "`filterJson` TEXT NOT NULL, `releaseIdsJson` TEXT NOT NULL, `playedUpTo` INTEGER NOT NULL, `active` INTEGER NOT NULL)",
        )
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_listening_paths_createdAt` ON `listening_paths` (`createdAt`)")
    }
}

/** A person's say on the moods of a release. */
private val USER_CATALOG_14_15 = object : Migration(14, 15) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `mood_overrides` (`releaseId` INTEGER NOT NULL, `moods` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`releaseId`))")
    }
}

/** Every migration of added.db, oldest first (also run by UserCatalogMigrationTest). */
internal val USER_CATALOG_MIGRATIONS = arrayOf(
    USER_CATALOG_1_2, USER_CATALOG_2_3, USER_CATALOG_3_4, USER_CATALOG_4_5, USER_CATALOG_5_6, USER_CATALOG_6_7, USER_CATALOG_7_8, USER_CATALOG_8_9, USER_CATALOG_9_10, USER_CATALOG_10_11, USER_CATALOG_11_12, USER_CATALOG_12_13, USER_CATALOG_13_14, USER_CATALOG_14_15,
)

/** The catalog database is only a cache of the bundled catalog: it is rebuilt from the assets. */
fun RoomDatabase.Builder<DiscographyDatabase>.configureCatalog(): RoomDatabase.Builder<DiscographyDatabase> =
    fallbackToDestructiveMigration(dropAllTables = true)

/** Single file (no WAL sidecar) so Android Auto Backup always copies a consistent DB. */
fun RoomDatabase.Builder<ListeningDatabase>.configureListening(): RoomDatabase.Builder<ListeningDatabase> =
    setJournalMode(RoomDatabase.JournalMode.TRUNCATE)

fun RoomDatabase.Builder<UserCatalogDatabase>.configureUserCatalog(): RoomDatabase.Builder<UserCatalogDatabase> =
    addMigrations(*USER_CATALOG_MIGRATIONS).setJournalMode(RoomDatabase.JournalMode.TRUNCATE)

/** The log of the updates (a few days of it, see `LastfmDao.pruneLog`). */
private val LASTFM_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `lastfm_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `at` INTEGER NOT NULL, `kind` TEXT NOT NULL, `result` TEXT NOT NULL, " +
                "`durationMs` INTEGER NOT NULL, `added` INTEGER NOT NULL, `learned` INTEGER NOT NULL, `attempt` INTEGER NOT NULL, `detail` TEXT)",
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_lastfm_log_at` ON `lastfm_log` (`at`)")
    }
}

/** The moods read from Last.fm tags. */
private val LASTFM_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `album_moods` (`releaseId` INTEGER PRIMARY KEY NOT NULL, `tagsJson` TEXT NOT NULL, `moods` TEXT NOT NULL, `checkedAt` INTEGER NOT NULL)",
        )
    }
}

/** Every migration of lastfm.db, oldest first (also run by LastfmMigrationTest). */
internal val LASTFM_MIGRATIONS = arrayOf(LASTFM_1_2, LASTFM_2_3)

/** Downloaded history: a single file too, and never wiped by a schema change (see [LastfmDatabase]). */
fun RoomDatabase.Builder<LastfmDatabase>.configureLastfm(): RoomDatabase.Builder<LastfmDatabase> =
    addMigrations(*LASTFM_MIGRATIONS).setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
