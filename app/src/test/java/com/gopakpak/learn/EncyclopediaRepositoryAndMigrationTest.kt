package com.gopakpak.learn

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.encyclopedia.data.EncyclopediaContentLoader
import com.gopakpak.learn.encyclopedia.data.EncyclopediaRepository
import com.gopakpak.learn.encyclopedia.data.EncyclopediaSearchEngine
import com.gopakpak.learn.encyclopedia.model.EncyclopediaSearchScope
import com.gopakpak.learn.encyclopedia.ui.components.mapEncyclopediaDrawable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EncyclopediaRepositoryAndMigrationTest {

    private lateinit var context: Context
    private lateinit var db: GplDatabase
    private lateinit var repository: EncyclopediaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GplDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = EncyclopediaRepository(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun jsonAssetsContainAll13OfficialCategories15ArticlesAndSupportingData() {
        val manifest = EncyclopediaContentLoader.loadManifestSync(context)
        val supporting = EncyclopediaContentLoader.loadSupportingSync(context)

        val expectedCategories = listOf(
            "cat_01" to "Sejarah, Asal-usul dan Persebaran Pakpak",
            "cat_02" to "Wilayah dan Kehidupan Masyarakat",
            "cat_03" to "Marga dan Sistem Kekerabatan",
            "cat_04" to "Sulang Silima dan Struktur Sosial",
            "cat_05" to "Adat Istiadat dan Upacara Adat",
            "cat_06" to "Bahasa, Dialek dan Sastra Pakpak",
            "cat_07" to "Umpama dan Filosofi Kehidupan",
            "cat_08" to "Kesenian, Musik dan Tarian",
            "cat_09" to "Pakaian dan Perlengkapan Adat",
            "cat_10" to "Rumah Adat dan Arsitektur",
            "cat_11" to "Makanan dan Kuliner Tradisional",
            "cat_12" to "Tokoh dan Sejarah Perjuangan Pakpak",
            "cat_13" to "Warisan Budaya dan Pengetahuan Lokal"
        )

        val sortedCats = manifest.categories.sortedBy { it.order }
        assertEquals(13, sortedCats.size)
        expectedCategories.forEachIndexed { idx, (id, name) ->
            assertEquals(idx + 1, sortedCats[idx].order)
            assertEquals(id, sortedCats[idx].id)
            assertEquals(name, sortedCats[idx].name)
        }

        assertEquals(15, manifest.articles.size)
        assertEquals(15, manifest.articles.map { it.id }.distinct().size)
        sortedCats.forEach { cat ->
            assertTrue(
                "Category ${cat.id} must have at least 1 article",
                manifest.articles.any { it.categoryId == cat.id }
            )
        }
        manifest.articles.forEach { article ->
            assertTrue(article.title.isNotBlank())
            assertTrue(article.summary.isNotBlank())
            assertTrue(article.sections.isNotEmpty())
            assertEquals(article.sections.size, article.sections.map { it.id }.distinct().size)
            assertTrue(article.verificationStatus.isNotBlank())
            assertTrue(article.references.isNotEmpty())
        }

        assertEquals(5, supporting.suakProfiles.size)
        assertEquals(13, supporting.margaRecords.size)
        assertEquals(11, supporting.timelineEvents.size)
        assertEquals(8, supporting.faqs.size)
        assertEquals(28, supporting.glossaryTerms.size)
        assertEquals(8, supporting.oralTraditions.size)
        assertEquals(7, supporting.archives.size)
        assertEquals(23, supporting.references.size)
    }

    @Test
    fun allEncyclopediaContentAndAssetsAreFreeOfUrlsHtmlAndBrokenDrawables() {
        val manifestRaw = context.assets.open("encyclopedia/encyclopedia_manifest.json")
            .bufferedReader().use { it.readText() }
        val supportingRaw = context.assets.open("encyclopedia/encyclopedia_supporting.json")
            .bufferedReader().use { it.readText() }

        val forbiddenPatterns = listOf("http://", "https://", "www.", "<a href", "<href")
        for (pattern in forbiddenPatterns) {
            assertFalse("Manifest JSON must not contain $pattern", manifestRaw.contains(pattern, ignoreCase = true))
            assertFalse("Supporting JSON must not contain $pattern", supportingRaw.contains(pattern, ignoreCase = true))
        }

        val manifest = EncyclopediaContentLoader.loadManifestSync(context)
        val supporting = EncyclopediaContentLoader.loadSupportingSync(context)

        val mappedDrawables = manifest.articles.flatMap { it.images }
        assertTrue(mappedDrawables.isNotEmpty())
        mappedDrawables.forEach { asset ->
            val resId = mapEncyclopediaDrawable(asset.drawableName)
            assertNotNull("Drawable ${asset.drawableName} must map to R.drawable", resId)
            val drawable = context.resources.getDrawable(resId!!, null)
            assertNotNull("Drawable resource ${asset.drawableName} must load", drawable)
        }

        // Verify Lobat (bamboo flute) vs Pelleng (ceremonial rice dish) are cleanly distinguished
        val faqLobat = supporting.faqs.first { it.id == "FAQ-06" }
        assertTrue(faqLobat.answer.contains("alat musik tiup", ignoreCase = true))
        assertTrue(faqLobat.answer.contains("Pelleng", ignoreCase = true))
        val glsLobat = supporting.glossaryTerms.first { it.id == "GLS-10" }
        assertTrue(glsLobat.meaning.contains("Alat musik tiup", ignoreCase = true))
    }

    @Test
    fun offlineSearchEngineHandlesAllScopesCaseWhitespaceHyphensAndEdgeCases() {
        val manifest = EncyclopediaContentLoader.loadManifestSync(context)
        val supporting = EncyclopediaContentLoader.loadSupportingSync(context)

        // Blank & whitespace queries return empty
        assertTrue(EncyclopediaSearchEngine.search("", EncyclopediaSearchScope.ALL, manifest, supporting).isEmpty())
        assertTrue(EncyclopediaSearchEngine.search("   ", EncyclopediaSearchScope.ALL, manifest, supporting).isEmpty())

        // Case-insensitive + extra whitespace + hyphen variant
        val sulangResults = EncyclopediaSearchEngine.search("  sulang-SILIMA ", EncyclopediaSearchScope.ARTICLE, manifest, supporting)
        assertTrue(sulangResults.any { it.key == "art:ART-04-01" })

        val njuahResults = EncyclopediaSearchEngine.search("njuahnjuah", EncyclopediaSearchScope.FAQ, manifest, supporting)
        assertTrue(njuahResults.any { it.key == "faq:FAQ-01" })

        // Glossary, Oral Tradition, Timeline, Marga, Suak, Archive, Reference
        assertTrue(
            EncyclopediaSearchEngine.search("Binangun", EncyclopediaSearchScope.GLOSSARY, manifest, supporting)
                .any { it.key == "gls:GLS-03" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Merodong", EncyclopediaSearchScope.ORAL_TRADITION, manifest, supporting)
                .any { it.key == "tlis:TLIS-05" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("2003", EncyclopediaSearchScope.TIMELINE, manifest, supporting)
                .any { it.key == "tl:TL-09" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Tumanggor", EncyclopediaSearchScope.MARGA, manifest, supporting)
                .any { it.key == "mrg:MRG-10" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Kelasen", EncyclopediaSearchScope.SUAK, manifest, supporting)
                .any { it.key == "suak:SUAK-05" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Vuuren", EncyclopediaSearchScope.ARCHIVE, manifest, supporting)
                .any { it.key == "ars:ARS-01" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Agustono", EncyclopediaSearchScope.REFERENCE, manifest, supporting)
                .any { it.key == "ref:REF-01" }
        )

        // Non-matching query returns empty without crashing
        assertTrue(EncyclopediaSearchEngine.search("xyzqwerty98765", EncyclopediaSearchScope.ALL, manifest, supporting).isEmpty())
    }

    @Test
    fun migration3To4PreservesAllLegacyGplDataAndCreatesEncyclopediaTables() = runBlocking {
        val dbName = "migration_3_4_test_${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val v3Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(sqLiteDb: SupportSQLiteDatabase) {
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learner_profile` (`id` INTEGER NOT NULL, `displayName` TEXT NOT NULL, `avatarEmoji` TEXT NOT NULL, `xp` INTEGER NOT NULL, `coins` INTEGER NOT NULL, `streakDays` INTEGER NOT NULL, `lastActiveEpochDay` INTEGER NOT NULL, `totalCorrectAnswers` INTEGER NOT NULL, `totalSessions` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `user_settings` (`id` INTEGER NOT NULL, `darkMode` INTEGER NOT NULL, `soundEnabled` INTEGER NOT NULL, `bgmEnabled` INTEGER NOT NULL, `sfxVolume` REAL NOT NULL, `bgmVolume` REAL NOT NULL, `fontScalePreset` INTEGER NOT NULL, `dailyGoalXp` INTEGER NOT NULL, `remindersEnabled` INTEGER NOT NULL, `legacyMigrated` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `lesson_progress` (`lessonId` TEXT NOT NULL, `completed` INTEGER NOT NULL, `progressPercent` INTEGER NOT NULL, `rewardClaimed` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`lessonId`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `favorites` (`key` TEXT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`key`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learning_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `detail` TEXT NOT NULL, `xpEarned` INTEGER NOT NULL, `coinsEarned` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `coin_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` INTEGER NOT NULL, `type` TEXT NOT NULL, `description` TEXT NOT NULL, `timestamp` INTEGER NOT NULL)"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `word_quest_levels` (`levelKey` TEXT NOT NULL, `worldId` INTEGER NOT NULL, `level` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `bestStars` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`levelKey`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `game_summaries` (`gameId` TEXT NOT NULL, `gamesPlayed` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL, `unlockedLevel` INTEGER NOT NULL, `totalCorrect` INTEGER NOT NULL, `totalMistakes` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`gameId`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `icon` TEXT NOT NULL, `unlocked` INTEGER NOT NULL, `unlockedAt` INTEGER, `progress` INTEGER NOT NULL, `target` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `learned_words` (`normalizedWord` TEXT NOT NULL, `pakpak` TEXT NOT NULL, `indonesia` TEXT NOT NULL, `learnedAt` INTEGER NOT NULL, PRIMARY KEY(`normalizedWord`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `completed_content` (`contentKey` TEXT NOT NULL, `type` TEXT NOT NULL, `completedAt` INTEGER NOT NULL, PRIMARY KEY(`contentKey`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_puzzle_photos` (`photoId` TEXT NOT NULL, `title` TEXT NOT NULL, `imagePath` TEXT NOT NULL, `thumbPath` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `defaultMode` TEXT NOT NULL, `defaultCols` INTEGER NOT NULL, `defaultRows` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `lastPlayedAt` INTEGER, PRIMARY KEY(`photoId`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_puzzle_records` (`recordKey` TEXT NOT NULL, `photoId` TEXT NOT NULL, `mode` TEXT NOT NULL, `cols` INTEGER NOT NULL, `rows` INTEGER NOT NULL, `bestTimeSeconds` INTEGER, `bestTimeAchievedAt` INTEGER, `bestMoves` INTEGER, `bestMovesAchievedAt` INTEGER, `attempts` INTEGER NOT NULL, `completions` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`recordKey`))"
                        )
                        sqLiteDb.execSQL(
                            "CREATE TABLE IF NOT EXISTS `custom_puzzle_sessions` (`sessionId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `photoId` TEXT NOT NULL, `photoTitle` TEXT NOT NULL, `mode` TEXT NOT NULL, `cols` INTEGER NOT NULL, `rows` INTEGER NOT NULL, `status` TEXT NOT NULL, `moves` INTEGER NOT NULL, `elapsedSeconds` INTEGER NOT NULL, `mistakes` INTEGER NOT NULL, `isNewBestTime` INTEGER NOT NULL, `isNewBestMoves` INTEGER NOT NULL, `finishedAt` INTEGER NOT NULL)"
                        )

                        sqLiteDb.execSQL(
                            "INSERT INTO learner_profile (`id`, `displayName`, `avatarEmoji`, `xp`, `coins`, `streakDays`, `lastActiveEpochDay`, `totalCorrectAnswers`, `totalSessions`, `createdAt`) VALUES (1, 'Njuah Tester', '🌿', 350, 180, 5, 19000, 22, 8, 1000)"
                        )
                        sqLiteDb.execSQL(
                            "INSERT INTO lesson_progress (`lessonId`, `completed`, `progressPercent`, `rewardClaimed`, `updatedAt`) VALUES ('kosakata', 1, 100, 1, 1000)"
                        )
                        sqLiteDb.execSQL(
                            "INSERT INTO game_summaries (`gameId`, `gamesPlayed`, `bestScore`, `unlockedLevel`, `totalCorrect`, `totalMistakes`, `updatedAt`) VALUES ('puzzle_gambar', 5, 590, 6, 45, 7, 1000)"
                        )
                        sqLiteDb.execSQL(
                            "INSERT INTO favorites (`key`, `type`, `title`, `subtitle`, `createdAt`) VALUES ('umpama:3', 'Umpama', 'Petuah', 'Arti', 1000)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v3Helper.writableDatabase
        v3Helper.close()

        val migratedDb = Room.databaseBuilder(context, GplDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(GplDatabase.MIGRATION_1_2, GplDatabase.MIGRATION_2_3, GplDatabase.MIGRATION_3_4)
            .build()
        try {
            val profile = migratedDb.profileDao().getProfile()
            assertEquals("Njuah Tester", profile?.displayName)
            assertEquals(180, profile?.coins)
            assertTrue(migratedDb.lessonProgressDao().getById("kosakata")?.completed == true)
            assertEquals(6, migratedDb.gameSummaryDao().getById("puzzle_gambar")?.unlockedLevel)
            assertEquals(1, migratedDb.favoriteDao().count())

            val migRepo = EncyclopediaRepository(context, migratedDb)
            val manifest = migRepo.loadManifest()
            val art = manifest.articles.first()
            assertTrue(migRepo.toggleBookmark(art, nowMs = 5000L))
            assertEquals(1, migRepo.bookmarksFlow.first().size)
            assertEquals(0, migRepo.favoritesFlow.first().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun bookmarkFavoriteReadingProgressAndHistoryAreStrictlySeparatedAndPersist() = runBlocking {
        val manifest = repository.loadManifest()
        val artA = manifest.articles[0]
        val artB = manifest.articles[1]

        // Bookmark A only -> Favorites must stay empty
        assertTrue(repository.toggleBookmark(artA, nowMs = 1000L))
        assertEquals(listOf(artA.id), repository.bookmarksFlow.first().map { it.articleId })
        assertTrue(repository.favoritesFlow.first().isEmpty())

        // Favorite B only -> Bookmarks must stay only [artA]
        assertTrue(repository.toggleFavorite(artB, nowMs = 2000L))
        assertEquals(listOf(artB.id), repository.favoritesFlow.first().map { it.articleId })
        assertEquals(listOf(artA.id), repository.bookmarksFlow.first().map { it.articleId })

        // Save reading position on artA -> progress + history + bookmark lastReadAt updated
        repository.saveReadingProgress(
            article = artA,
            lastSectionId = artA.sections.first().id,
            lastSectionTitle = artA.sections.first().title,
            scrollItemIndex = 4,
            scrollItemOffset = 95,
            progressPercent = 64,
            nowMs = 3000L
        )
        repository.recordArticleOpened(artB, nowMs = 4000L)

        val savedA = repository.getReadingProgress(artA.id)
        assertNotNull(savedA)
        assertEquals(4, savedA!!.scrollItemIndex)
        assertEquals(95, savedA.scrollItemOffset)
        assertEquals(64, savedA.progressPercent)
        assertEquals(3000L, repository.bookmarksFlow.first().first().lastReadAt)

        val historyBeforeDelete = repository.historyFlow.first()
        assertEquals(2, historyBeforeDelete.size)
        assertEquals(artB.id, historyBeforeDelete.first().articleId)

        // Delete single history entry -> other history entry, bookmark, and favorite survive
        repository.deleteHistoryItem(artB.id)
        val historyAfterSingleDelete = repository.historyFlow.first()
        assertEquals(listOf(artA.id), historyAfterSingleDelete.map { it.articleId })
        assertEquals(1, repository.bookmarksFlow.first().size)
        assertEquals(1, repository.favoritesFlow.first().size)

        // Clear all history -> history empty, bookmark & favorite remain intact
        repository.clearHistory()
        assertTrue(repository.historyFlow.first().isEmpty())
        assertEquals(1, repository.bookmarksFlow.first().size)
        assertEquals(1, repository.favoritesFlow.first().size)
        assertNull(repository.bookmarksFlow.first().firstOrNull { it.articleId == artB.id })
    }
}
