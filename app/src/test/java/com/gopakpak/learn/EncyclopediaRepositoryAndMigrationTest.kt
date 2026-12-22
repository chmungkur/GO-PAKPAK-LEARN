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
import com.gopakpak.learn.encyclopedia.ui.components.mapVerifiedEncyclopediaDrawable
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

        val legacyArticleIds = listOf(
            "ART-01-01", "ART-01-02", "ART-02-01", "ART-03-01", "ART-04-01",
            "ART-05-01", "ART-06-01", "ART-06-02", "ART-07-01", "ART-08-01",
            "ART-09-01", "ART-10-01", "ART-11-01", "ART-12-01", "ART-13-01"
        )
        val newArticleIds = listOf(
            "ART-03-02", "ART-04-02", "ART-08-02",
            "ART-01-03", "ART-05-02", "ART-05-03", "ART-06-03", "ART-08-03", "ART-09-02",
            "ART-04-03", "ART-11-02", "ART-02-02", "ART-08-04", "ART-12-02"
        )
        assertEquals(29, manifest.articles.size)
        assertEquals(29, manifest.articles.map { it.id }.distinct().size)
        (legacyArticleIds + newArticleIds).forEach { aid ->
            assertTrue("Article $aid must be present", manifest.articles.any { it.id == aid })
        }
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
            assertTrue("Article ${article.id} must have conclusion", article.conclusion.isNotBlank())
            assertTrue(article.verificationStatus.isNotBlank())
            assertTrue(article.references.isNotEmpty())
            if (article.id in newArticleIds) {
                assertEquals("Sumber: Google.com", article.references.first())
            }
            val articleWords = article.summary.split(" ").size +
                article.introduction.split(" ").size +
                article.conclusion.split(" ").size +
                article.sections.sumOf { sec ->
                    sec.paragraphs.sumOf { it.split(" ").size } +
                        sec.bulletPoints.sumOf { it.split(" ").size }
                }
            assertTrue(
                "Article ${article.id} must have substantial depth (got $articleWords words)",
                articleWords >= 200
            )
        }
        assertEquals(
            "Sumber: Google.com",
            com.gopakpak.learn.encyclopedia.ui.components.ENCYCLOPEDIA_PUBLIC_SOURCE
        )

        assertEquals(5, supporting.suakProfiles.size)
        assertEquals(13, supporting.margaRecords.size)
        assertEquals(11, supporting.timelineEvents.size)
        assertEquals(30, supporting.faqs.size)
        (1..30).forEach { idx ->
            val faqId = "FAQ-${idx.toString().padStart(2, '0')}"
            assertTrue("FAQ $faqId must be present", supporting.faqs.any { it.id == faqId })
        }
        supporting.faqs.forEach { faq ->
            assertTrue(faq.question.isNotBlank())
            assertTrue(faq.answer.isNotBlank())
            assertEquals("Sumber: Google.com", faq.reference)
            assertFalse("FAQ ${faq.id} relatedNote must not retain old menu label", faq.relatedNote.contains("Lirik Lagu Pakpak"))
        }
        assertEquals(28, supporting.glossaryTerms.size)
        assertEquals(8, supporting.oralTraditions.size)
        assertEquals(7, supporting.archives.size)
        assertEquals(23, supporting.references.size)

        val stories = EncyclopediaContentLoader.loadStoriesSync(context)
        assertEquals(14, stories.stories.size)
        assertEquals(14, stories.stories.map { it.id }.distinct().size)
        listOf("STORY-09", "STORY-10", "STORY-11", "STORY-12", "STORY-13", "STORY-14").forEach { sid ->
            assertTrue("Story $sid must be present", stories.stories.any { it.id == sid })
        }
        stories.stories.forEach { story ->
            assertTrue(story.title.isNotBlank())
            assertTrue(story.classification.isNotBlank())
            assertTrue("Story ${story.id} must have multi-paragraph narrative", story.narrative.size >= 6)
            val narWords = story.narrative.sumOf { it.split(" ").size }
            assertTrue("Story ${story.id} must contain full readable story (got $narWords words)", narWords >= 220)
            assertTrue(story.culturalMeaning.isNotEmpty())
            assertEquals("Sumber: Google.com", story.sourceLabel)
            assertTrue("Story ${story.id} must not use generic/mismatched cover drawable", story.drawableName.isBlank())
            if (story.id in listOf("STORY-11", "STORY-12", "STORY-13", "STORY-14")) {
                assertEquals("TRADISI LISAN", story.verificationStatus)
            }
        }

        val songs = EncyclopediaContentLoader.loadSongsSync(context)
        assertEquals("Makna Lagu Pakpak", songs.title)
        assertEquals(EncyclopediaSearchScope.SONG.label, "Makna Lagu")
        assertEquals(19, songs.songs.size)
        assertEquals(19, songs.songs.map { it.id }.distinct().size)
        listOf("SONG-13", "SONG-14", "SONG-15", "SONG-16", "SONG-17", "SONG-18", "SONG-19").forEach { sid ->
            assertTrue("Song $sid must be present", songs.songs.any { it.id == sid })
        }
        songs.songs.forEach { song ->
            assertTrue(song.title.isNotBlank())
            assertTrue(song.category.isNotBlank())
            assertTrue("Song ${song.id} must explain background", song.background.isNotEmpty())
            assertTrue("Song ${song.id} must explain meaning", song.meaningAndMessage.isNotEmpty())
            assertTrue("Song ${song.id} must explain Pakpak terms/translation", song.translationText.isNotBlank())
            assertFalse("Copyrighted lyrics must not be copied verbatim for ${song.id}", song.lyricsAvailable)
            assertTrue(song.copyrightNotice.isNotBlank())
            assertEquals("Sumber: Google.com", song.sourceLabel)
            assertTrue("Song ${song.id} must not use generic/mismatched cover drawable", song.drawableName.isBlank())
            if (song.id == "SONG-17") {
                assertFalse(song.background.any { it.contains("bawaaan", ignoreCase = true) })
                assertTrue(song.background.any { it.contains("pembawaan", ignoreCase = true) })
            }
        }

        // Verify curated Word Quest data w4_048_lobat remains untouched
        val w4Raw = context.assets.open("wordquest/world4_budaya_pakpak.json")
            .bufferedReader().use { it.readText() }
        assertTrue("Curated w4_048_lobat must remain preserved", w4Raw.contains("\"w4_048_lobat\""))
    }

    @Test
    fun allEncyclopediaContentAndAssetsAreFreeOfUrlsHtmlAndBrokenDrawables() {
        val manifestRaw = context.assets.open("encyclopedia/encyclopedia_manifest.json")
            .bufferedReader().use { it.readText() }
        val supportingRaw = context.assets.open("encyclopedia/encyclopedia_supporting.json")
            .bufferedReader().use { it.readText() }
        val storiesRaw = context.assets.open("encyclopedia/encyclopedia_stories.json")
            .bufferedReader().use { it.readText() }
        val songsRaw = context.assets.open("encyclopedia/encyclopedia_songs.json")
            .bufferedReader().use { it.readText() }

        val forbiddenPatterns = listOf("http://", "https://", "www.", "<a href", "<href")
        for (pattern in forbiddenPatterns) {
            assertFalse("Manifest JSON must not contain $pattern", manifestRaw.contains(pattern, ignoreCase = true))
            assertFalse("Supporting JSON must not contain $pattern", supportingRaw.contains(pattern, ignoreCase = true))
            assertFalse("Stories JSON must not contain $pattern", storiesRaw.contains(pattern, ignoreCase = true))
            assertFalse("Songs JSON must not contain $pattern", songsRaw.contains(pattern, ignoreCase = true))
        }

        val manifest = EncyclopediaContentLoader.loadManifestSync(context)
        val supporting = EncyclopediaContentLoader.loadSupportingSync(context)

        // Mismatched/AI-generated/generic images must be removed from Ensiklopedia articles
        assertTrue(manifest.articles.first { it.id == "ART-02-01" }.images.isEmpty())
        assertTrue(manifest.articles.first { it.id == "ART-04-01" }.images.isEmpty())
        assertTrue(manifest.articles.first { it.id == "ART-05-03" }.images.isEmpty())
        assertTrue(manifest.articles.first { it.id == "ART-08-02" }.images.isEmpty())
        assertTrue(manifest.articles.first { it.id == "ART-09-02" }.images.isEmpty())

        val rejectedDrawables = listOf(
            "img_budaya_runggu",
            "img_budaya_busana_pakpak",
            "img_budaya_gerga_beraspati",
            "img_budaya_mejan",
            "img_hero_pakpak"
        )
        val allArticleImages = manifest.articles.flatMap { it.images }
        rejectedDrawables.forEach { rejected ->
            assertFalse(
                "Rejected drawable $rejected must not appear in Ensiklopedia manifest",
                allArticleImages.any { it.drawableName == rejected }
            )
            assertNull(
                "mapVerifiedEncyclopediaDrawable must block rejected drawable $rejected",
                mapVerifiedEncyclopediaDrawable(rejected)
            )
        }

        // Verify Sopo Mbelin caption matches actual photo (corrugated metal/seng roof, not ijuk)
        val sopoAsset = manifest.articles.first { it.id == "ART-10-01" }.images.single()
        assertEquals("img_budaya_sopo_mbelin", sopoAsset.drawableName)
        assertTrue(sopoAsset.caption.contains("atap seng", ignoreCase = true))
        assertFalse(sopoAsset.caption.contains("atap ijuk", ignoreCase = true))

        assertTrue(allArticleImages.isNotEmpty())
        val expectedVerified = setOf(
            "img_budaya_kalondang",
            "img_budaya_gung",
            "img_budaya_oles",
            "img_budaya_borgot",
            "img_budaya_sopo_mbelin",
            "img_budaya_pelleng"
        )
        assertEquals(expectedVerified, allArticleImages.map { it.drawableName }.toSet())
        allArticleImages.forEach { asset ->
            assertTrue(
                "Image source note must mark internal curation illustration for ${asset.drawableName}",
                asset.sourceNote.contains("Ilustrasi kurasi internal", ignoreCase = true)
            )
            val resId = mapVerifiedEncyclopediaDrawable(asset.drawableName)
            assertNotNull("Drawable ${asset.drawableName} must map via mapVerifiedEncyclopediaDrawable", resId)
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
        val stories = EncyclopediaContentLoader.loadStoriesSync(context)
        val songs = EncyclopediaContentLoader.loadSongsSync(context)

        // Blank & whitespace queries return empty
        assertTrue(EncyclopediaSearchEngine.search("", EncyclopediaSearchScope.ALL, manifest, supporting, stories, songs).isEmpty())
        assertTrue(EncyclopediaSearchEngine.search("   ", EncyclopediaSearchScope.ALL, manifest, supporting, stories, songs).isEmpty())

        // Case-insensitive + extra whitespace + hyphen variant
        val sulangResults = EncyclopediaSearchEngine.search("  sulang-SILIMA ", EncyclopediaSearchScope.ARTICLE, manifest, supporting, stories, songs)
        assertTrue(sulangResults.any { it.key == "art:ART-04-01" })

        val storyResults = EncyclopediaSearchEngine.search("Nantampuk Emmas", EncyclopediaSearchScope.STORY, manifest, supporting, stories, songs)
        assertTrue(storyResults.any { it.key == "story:STORY-01" })

        val sicikeResults = EncyclopediaSearchEngine.search("Sipitu Marga", EncyclopediaSearchScope.STORY, manifest, supporting, stories, songs)
        assertTrue(sicikeResults.any { it.key == "story:STORY-09" })

        val merbayoResults = EncyclopediaSearchEngine.search("Merbayo", EncyclopediaSearchScope.ARTICLE, manifest, supporting, stories, songs)
        assertTrue(merbayoResults.any { it.key == "art:ART-05-02" })

        val songResults = EncyclopediaSearchEngine.search("Cikala Le Pongpong", EncyclopediaSearchScope.SONG, manifest, supporting, stories, songs)
        assertTrue(songResults.any { it.key == "song:SONG-01" })
        assertTrue(songResults.first().categoryLabel.startsWith("Makna Lagu"))

        val njuahResults = EncyclopediaSearchEngine.search("njuahnjuah", EncyclopediaSearchScope.FAQ, manifest, supporting, stories, songs)
        assertTrue(njuahResults.any { it.key == "faq:FAQ-01" })

        val malesResults = EncyclopediaSearchEngine.search("Simbernaik", EncyclopediaSearchScope.FAQ, manifest, supporting, stories, songs)
        assertTrue(malesResults.any { it.key == "faq:FAQ-19" })

        val rungguResults = EncyclopediaSearchEngine.search("Keadilan Restoratif", EncyclopediaSearchScope.ARTICLE, manifest, supporting, stories, songs)
        assertTrue(rungguResults.any { it.key == "art:ART-04-03" })

        val kulinerResults = EncyclopediaSearchEngine.search("Ginaru", EncyclopediaSearchScope.ARTICLE, manifest, supporting, stories, songs)
        assertTrue(kulinerResults.any { it.key == "art:ART-11-02" })

        val lettoResults = EncyclopediaSearchEngine.search("Siberru Leto", EncyclopediaSearchScope.STORY, manifest, supporting, stories, songs)
        assertTrue(lettoResults.any { it.key == "story:STORY-12" })

        val tikanResults = EncyclopediaSearchEngine.search("Tikan Arnia", EncyclopediaSearchScope.SONG, manifest, supporting, stories, songs)
        assertTrue(tikanResults.any { it.key == "song:SONG-13" })

        // Glossary, Oral Tradition, Timeline, Marga, Suak, Archive, Reference
        assertTrue(
            EncyclopediaSearchEngine.search("Binangun", EncyclopediaSearchScope.GLOSSARY, manifest, supporting, stories, songs)
                .any { it.key == "gls:GLS-03" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Merodong", EncyclopediaSearchScope.ORAL_TRADITION, manifest, supporting, stories, songs)
                .any { it.key == "tlis:TLIS-05" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("2003", EncyclopediaSearchScope.TIMELINE, manifest, supporting, stories, songs)
                .any { it.key == "tl:TL-09" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Tumanggor", EncyclopediaSearchScope.MARGA, manifest, supporting, stories, songs)
                .any { it.key == "mrg:MRG-10" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Kelasen", EncyclopediaSearchScope.SUAK, manifest, supporting, stories, songs)
                .any { it.key == "suak:SUAK-05" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Vuuren", EncyclopediaSearchScope.ARCHIVE, manifest, supporting, stories, songs)
                .any { it.key == "ars:ARS-01" }
        )
        assertTrue(
            EncyclopediaSearchEngine.search("Agustono", EncyclopediaSearchScope.REFERENCE, manifest, supporting, stories, songs)
                .any { it.key == "ref:REF-01" }
        )

        // Short-token word-boundary precision: "lae" hits Lae Angkat/Lae Sibellen, not unrelated "melainkan"
        val laeResults = EncyclopediaSearchEngine.search("lae", EncyclopediaSearchScope.STORY, manifest, supporting, stories, songs)
        assertTrue(laeResults.any { it.key == "story:STORY-14" })
        val odaResults = EncyclopediaSearchEngine.search("oda", EncyclopediaSearchScope.ALL, manifest, supporting, stories, songs)
        assertTrue(
            "Short token 'oda' must not falsely hit words like 'modern' or 'periode'",
            odaResults.none { it.snippet.contains("modern", ignoreCase = true) && !it.snippet.contains("oda", ignoreCase = true) }
        )

        // Non-matching query returns empty without crashing
        assertTrue(EncyclopediaSearchEngine.search("xyzqwerty98765", EncyclopediaSearchScope.ALL, manifest, supporting, stories, songs).isEmpty())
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

    @Test
    fun storiesAndSongsReuseRoomV4PersistenceTablesWithoutSchemaChange() = runBlocking {
        val story = repository.loadStories().stories.first()
        val song = repository.loadSongs().songs.first()
        val storyRec = story.toBookmarkRecord()
        val songRec = song.toBookmarkRecord()

        assertTrue(repository.toggleBookmark(storyRec, nowMs = 10_000L))
        assertTrue(repository.toggleFavorite(songRec, nowMs = 11_000L))
        repository.recordArticleOpened(storyRec, nowMs = 12_000L)
        repository.saveReadingProgress(
            article = songRec,
            lastSectionId = "meaning",
            lastSectionTitle = "Makna & Pesan",
            scrollItemIndex = 3,
            scrollItemOffset = 40,
            progressPercent = 72,
            nowMs = 13_000L
        )

        assertTrue(repository.bookmarksFlow.first().any { it.articleId == story.id })
        assertTrue(repository.favoritesFlow.first().any { it.articleId == song.id })
        assertEquals(72, repository.getReadingProgress(song.id)?.progressPercent)
        assertTrue(repository.historyFlow.first().any { it.articleId == story.id })
        assertTrue(repository.historyFlow.first().any { it.articleId == song.id })
    }
}
