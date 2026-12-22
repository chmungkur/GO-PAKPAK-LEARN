package com.gopakpak.learn

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.local.GplDatabase
import com.gopakpak.learn.data.local.LearnerProfileEntity
import com.gopakpak.learn.data.local.UserSettingsEntity
import com.gopakpak.learn.encyclopedia.data.EncyclopediaRepository
import com.gopakpak.learn.encyclopedia.ui.EncyclopediaViewModel
import com.gopakpak.learn.ui.GplAppShell
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.viewmodel.GplUiState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class EncyclopediaUiAndContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: GplDatabase
    private lateinit var encViewModel: EncyclopediaViewModel

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, GplDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        encViewModel = EncyclopediaViewModel(
            application = app,
            repository = EncyclopediaRepository(app, db)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun renderShell(
        darkTheme: Boolean = false,
        fontScalePreset: Int = 1,
        onFontScaleChange: (Int) -> Unit = {}
    ) {
        val state = GplUiState(
            profile = LearnerProfileEntity(displayName = "Pembaca Pakpak", coins = 120),
            settings = UserSettingsEntity(
                darkMode = darkTheme,
                soundEnabled = false,
                fontScalePreset = fontScalePreset
            )
        )
        composeRule.setContent {
            GplAppTheme(darkTheme = darkTheme, fontScalePreset = fontScalePreset) {
                GplAppShell(
                    uiState = state,
                    onPlaySfx = {},
                    onToggleSound = {},
                    onSetDarkMode = {},
                    onSetBgmEnabled = {},
                    onSetSfxVolume = {},
                    onSetBgmVolume = {},
                    onSetFontScalePreset = onFontScaleChange,
                    onSetRemindersEnabled = {},
                    onUpdateIdentity = { _, _ -> },
                    onToggleLessonCompleted = { _, _ -> },
                    onMarkWordLearned = { _, _ -> },
                    onToggleFavorite = { _, _, _, _ -> },
                    onLogActivity = { _, _, _, _, _ -> },
                    onEarnCoins = { _, _ -> },
                    onSpendCoins = { _, _ -> true },
                    onRecordWordQuestResult = { _, _, _, _, _, _, _ -> },
                    onRecordCocokkanKataResult = { _, _, _, _, _, _ -> },
                    onRecordSusunKalimatResult = { _, _, _, _, _, _ -> },
                    onRecordBonusGameResult = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    onRecordQuizSession = { _, _, _, _ -> },
                    onClearHistory = {},
                    onClearCoinTransactions = {},
                    onResetGameProgress = {},
                    encyclopediaViewModel = encViewModel
                )
            }
        }
    }

    private fun openEncyclopediaFromHome() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_lazy_list")
            .performScrollToNode(hasTestTag("home_encyclopedia_portal_card"))
        composeRule.onNodeWithTag("home_encyclopedia_portal_card")
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun homePortalOpensEncyclopediaAndNavigatesCategoriesReaderTocBookmarkFavoriteFontAndLibrary() {
        var capturedFontPreset = 1
        renderShell(onFontScaleChange = { capturedFontPreset = it })

        // Existing 6 quick actions remain intact alongside standalone Encyclopedia portal card
        composeRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("home_action_learn"))
        composeRule.onNodeWithTag("home_action_learn").assertIsDisplayed()
        composeRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("home_action_umpama"))
        composeRule.onNodeWithTag("home_action_umpama").assertIsDisplayed()

        // Open Encyclopedia Home
        openEncyclopediaFromHome()
        composeRule.onNodeWithText("Ensiklopedia Pakpak").assertIsDisplayed()

        // Verify all 13 categories are reachable
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_category_card_cat_01"))
        for (i in 1..13) {
            val catId = "cat_${i.toString().padStart(2, '0')}"
            composeRule.onNodeWithTag("enc_category_card_$catId").performScrollTo().assertIsDisplayed()
        }

        // Open Category 4 -> Article ART-04-01 (Sulang Silima)
        composeRule.onNodeWithTag("enc_category_card_cat_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_article_card_ART-04-01").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reader_title").assertIsDisplayed()

        // Verify ZERO URLs appear in reader
        assertEquals(
            0,
            composeRule.onAllNodesWithText("http", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size
        )

        // Open TOC modal and jump to references section
        composeRule.onNodeWithTag("reader_toc_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toc_item_references").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reference_source_card").assertIsDisplayed()
        composeRule.onNodeWithText("Sumber: Google.com").assertIsDisplayed()

        // Scroll back to header, toggle Bookmark & Favorite separately, and change font size preset
        composeRule.onNodeWithTag("enc_reader_list").performScrollToNode(hasTestTag("enc_reader_title"))
        composeRule.onNodeWithTag("reader_bookmark_button").performClick()
        composeRule.onNodeWithTag("reader_favorite_button").performClick()
        composeRule.onNodeWithTag("reader_font_size_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_font_preset_2").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(2, capturedFontPreset)

        // Navigate back to Encyclopedia Home -> open Library -> verify Bookmark, Favorite, History tabs
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_library_bookmarks"))
        composeRule.onNodeWithTag("enc_library_bookmarks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_bookmark_card_ART-04-01").assertIsDisplayed()

        composeRule.onNodeWithTag("enc_library_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_favorite_card_ART-04-01").assertIsDisplayed()

        composeRule.onNodeWithTag("enc_library_tab_2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_history_card_ART-04-01").assertIsDisplayed()

        // Clear all reading history while keeping bookmark & favorite
        composeRule.onNodeWithTag("enc_clear_history_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_confirm_clear_history").performClick()
        composeRule.waitUntil(3_000L) {
            composeRule.onAllNodesWithText("Riwayat Bacaan Kosong").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Riwayat Bacaan Kosong").assertIsDisplayed()

        // Directly remove favorite and bookmark via ID-based Library actions
        composeRule.onNodeWithTag("enc_library_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_remove_favorite_ART-04-01").performClick()
        composeRule.waitUntil(3_000L) {
            composeRule.onAllNodesWithText("Belum Ada Artikel Favorit").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Belum Ada Artikel Favorit").assertIsDisplayed()

        composeRule.onNodeWithTag("enc_library_tab_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_bookmark_card_ART-04-01").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_remove_bookmark_ART-04-01").performClick()
        composeRule.waitUntil(3_000L) {
            composeRule.onAllNodesWithText("Belum Ada Bookmark").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Belum Ada Bookmark").assertIsDisplayed()
    }

    @Test
    fun offlineSearchAndAllSupportingKnowledgeScreensRenderCleanly() {
        renderShell()
        openEncyclopediaFromHome()

        // Search flow -> navigate directly to Pelleng article
        composeRule.onNodeWithTag("enc_open_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_search_input").performTextInput("Pelleng")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_search_list").performScrollToNode(hasTestTag("enc_search_result_art:ART-11-01"))
        composeRule.onNodeWithTag("enc_search_result_art:ART-11-01").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reader_title").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()

        // 5 Suak
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_shortcut_suak"))
        composeRule.onNodeWithTag("enc_shortcut_suak").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_suak_list").performScrollToNode(hasTestTag("enc_suak_card_SUAK-01"))
        composeRule.onNodeWithTag("enc_suak_card_SUAK-01").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_suak_list").performScrollToNode(hasTestTag("enc_suak_card_SUAK-05"))
        composeRule.onNodeWithTag("enc_suak_card_SUAK-05").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()

        // Marga
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_shortcut_marga"))
        composeRule.onNodeWithTag("enc_shortcut_marga").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Catatan & Batasan Dokumentasi Marga").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_marga_list").performScrollToNode(hasTestTag("enc_marga_card_MRG-01"))
        composeRule.onNodeWithTag("enc_marga_card_MRG-01").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()

        // Timeline
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_shortcut_timeline"))
        composeRule.onNodeWithTag("enc_shortcut_timeline").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_timeline_list").performScrollToNode(hasTestTag("enc_timeline_card_TL-01"))
        composeRule.onNodeWithTag("enc_timeline_card_TL-01").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_timeline_list").performScrollToNode(hasTestTag("enc_timeline_card_TL-09"))
        composeRule.onNodeWithTag("enc_timeline_card_TL-09").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()

        // FAQ
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_shortcut_faq"))
        composeRule.onNodeWithTag("enc_shortcut_faq").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_faq_list").performScrollToNode(hasTestTag("enc_faq_card_FAQ-06"))
        composeRule.onNodeWithTag("enc_faq_card_FAQ-06").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_faq_list").performScrollToNode(hasTestTag("enc_faq_article_FAQ-06_ART-08-01"))
        composeRule.onNodeWithTag("enc_faq_article_FAQ-06_ART-08-01").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()

        // Glossary
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_shortcut_glossary"))
        composeRule.onNodeWithTag("enc_shortcut_glossary").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_glossary_list").performScrollToNode(hasTestTag("enc_glossary_card_GLS-01"))
        composeRule.onNodeWithTag("enc_glossary_card_GLS-01").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()

        // Oral Traditions
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_shortcut_oral"))
        composeRule.onNodeWithTag("enc_shortcut_oral").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_oral_list").performScrollToNode(hasTestTag("enc_oral_card_TLIS-01"))
        composeRule.onNodeWithTag("enc_oral_card_TLIS-01").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()

        // Archives & Plain-text References
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_shortcut_archives"))
        composeRule.onNodeWithTag("enc_shortcut_archives").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_archive_list").performScrollToNode(hasTestTag("enc_archive_card_ARS-01"))
        composeRule.onNodeWithTag("enc_archive_card_ARS-01").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_archive_ref_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("23 Sumber Terinventarisasi").assertIsDisplayed()
    }

    @Test
    fun searchTargetNavigationFocusesAndExpandsFaqGlossaryAndTimeline() {
        renderShell()
        openEncyclopediaFromHome()

        composeRule.onNodeWithTag("enc_open_search_button").performClick()
        composeRule.waitForIdle()

        // FAQ target -> auto-scrolls and expands FAQ-06
        composeRule.onNodeWithTag("enc_scope_faq").performScrollTo().performClick()
        composeRule.onNodeWithTag("enc_search_input").performTextInput("Lobat")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_search_list").performScrollToNode(hasTestTag("enc_search_result_faq:FAQ-06"))
        composeRule.onNodeWithTag("enc_search_result_faq:FAQ-06").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_faq_card_FAQ-06").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_faq_article_FAQ-06_ART-08-01").assertIsDisplayed()

        // Back to Search -> Timeline target TL-02
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()
        encViewModel.setSearchQuery("")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_scope_timeline").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_search_input").performTextInput("Mejan")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_search_list").performScrollToNode(hasTestTag("enc_search_result_tl:TL-02"))
        composeRule.onNodeWithTag("enc_search_result_tl:TL-02").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_timeline_card_TL-02").assertIsDisplayed()

        // Back to Search -> Glossary target GLS-01
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()
        encViewModel.setSearchQuery("")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_scope_glossary").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_search_input").performTextInput("Abin-abin")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_search_list").performScrollToNode(hasTestTag("enc_search_result_gls:GLS-01"))
        composeRule.onNodeWithTag("enc_search_result_gls:GLS-01").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_glossary_card_GLS-01").assertIsDisplayed()
    }

    @Test
    fun readerSavesAndRestoresScrollPositionWithoutIndexShift() {
        renderShell()
        openEncyclopediaFromHome()

        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_category_card_cat_04"))
        composeRule.onNodeWithTag("enc_category_card_cat_04").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_article_card_ART-04-01").performClick()
        composeRule.waitForIdle()

        // Jump via TOC to references section, wait for progress save, then leave article
        composeRule.onNodeWithTag("reader_toc_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toc_item_references").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reference_source_card").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()

        // Reopen article -> resume banner should appear and restore cleanly to references
        composeRule.onNodeWithTag("enc_article_card_ART-04-01").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_resume_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("reader_resume_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reference_source_card").assertIsDisplayed()
    }

    @Test
    fun fourMainMenusOpenArticlesHubStoriesSongsAndFaqWithSourceLabel() {
        renderShell()
        openEncyclopediaFromHome()

        // All 4 main menus visible on Home (Makna Lagu Pakpak replaces Lirik Lagu Pakpak)
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_menu_articles"))
        composeRule.onNodeWithTag("enc_menu_articles").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_menu_stories").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_menu_songs").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_menu_faq").assertIsDisplayed()
        composeRule.onNodeWithText("Makna Lagu Pakpak").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Lirik Lagu Pakpak", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size
        )

        // 1. Artikel Hub -> search new focused article ART-11-02 (Kuliner selain Pelleng)
        composeRule.onNodeWithTag("enc_menu_articles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_articles_search_input").performTextInput("Ginaru")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_articles_hub_list").performScrollToNode(hasTestTag("enc_hub_article_card_ART-11-02"))
        composeRule.onNodeWithTag("enc_hub_article_card_ART-11-02").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reader_title").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_reader_list").performScrollToNode(hasTestTag("enc_article_conclusion"))
        composeRule.onNodeWithTag("enc_article_conclusion").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_reader_list").performScrollToNode(hasTestTag("enc_reference_source_card"))
        composeRule.onNodeWithText("Sumber: Google.com").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()

        // 2. Cerita Pakpak -> open STORY-12 (Siberru Leto)
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_menu_stories"))
        composeRule.onNodeWithTag("enc_menu_stories").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_stories_list").performScrollToNode(hasTestTag("enc_story_card_STORY-12"))
        composeRule.onNodeWithTag("enc_story_card_STORY-12").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_story_reader_title").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("http", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size
        )
        composeRule.onNodeWithTag("enc_story_reader_list").performScrollToNode(hasTestTag("enc_reference_source_card"))
        composeRule.onNodeWithText("Sumber: Google.com").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()

        // 3. Makna Lagu Pakpak -> open SONG-13 (Tikan Arnia) and verify no old Lirik Lagu Pakpak header
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_menu_songs"))
        composeRule.onNodeWithTag("enc_menu_songs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Makna Lagu Pakpak").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_songs_list").performScrollToNode(hasTestTag("enc_song_card_SONG-13"))
        composeRule.onNodeWithTag("enc_song_card_SONG-13").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_song_reader_title").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("LIRIK LAGU PAKPAK", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeRule.onAllNodesWithText("http", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size
        )
        composeRule.onNodeWithTag("enc_song_reader_list").performScrollToNode(hasText("Terjemahan & Penjelasan Istilah Pakpak"))
        composeRule.onNodeWithText("Terjemahan & Penjelasan Istilah Pakpak").assertIsDisplayed()
        composeRule.onNodeWithTag("enc_song_reader_list").performScrollToNode(hasTestTag("enc_reference_source_card"))
        composeRule.onNodeWithText("Sumber: Google.com").assertIsDisplayed()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.onNodeWithTag("top_back_button").performClick()
        composeRule.waitForIdle()

        // 4. FAQ -> search Itak Gurgur and expand FAQ-26
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_menu_faq"))
        composeRule.onNodeWithTag("enc_menu_faq").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_faq_search_input").performTextInput("Itak Gurgur")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_faq_list").performScrollToNode(hasTestTag("enc_faq_card_FAQ-26"))
        composeRule.onNodeWithTag("enc_faq_card_FAQ-26").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sumber: Google.com", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp")
    fun darkModeLargeTextAndNarrowScreenRenderCleanly() {
        renderShell(darkTheme = true, fontScalePreset = 2)
        openEncyclopediaFromHome()
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasTestTag("enc_category_card_cat_01"))
        composeRule.onNodeWithTag("enc_category_card_cat_01").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_article_card_ART-01-01").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reader_title").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w700dp-h900dp")
    fun tabletLayoutRendersEncyclopediaWithNavigationRailCleanly() {
        renderShell(darkTheme = false, fontScalePreset = 1)
        openEncyclopediaFromHome()
        composeRule.onNodeWithTag("enc_home_list").performScrollToNode(hasText("13 Kategori Utama Ensiklopedia"))
        composeRule.onNodeWithTag("enc_category_card_cat_08").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_article_card_ART-08-01").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enc_reader_title").assertIsDisplayed()
    }
}
