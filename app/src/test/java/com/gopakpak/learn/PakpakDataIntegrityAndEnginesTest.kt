package com.gopakpak.learn

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.content.ConversationData
import com.gopakpak.learn.data.content.PakpakContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PakpakDataIntegrityAndEnginesTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun pakpakVocabularyAndAssetsLoadIntact() {
        assertTrue(PakpakVocabulary.kosakataDasar.size > 200)
        assertTrue(
            PakpakVocabulary.kosakataDasar.any {
                it.pakpak.equals("mangan", ignoreCase = true) &&
                    it.indonesia.equals("makan", ignoreCase = true)
            }
        )
        assertTrue(
            PakpakVocabulary.kosakataDasar.any {
                it.pakpak.equals("meddem", ignoreCase = true) &&
                    it.indonesia.equals("tidur", ignoreCase = true)
            }
        )
        assertTrue(PakpakAnimalVocabulary.data.isNotEmpty())

        val convGroups = ConversationData.getAllConversations()
        assertEquals(5, convGroups.size)
        assertEquals(25, convGroups.sumOf { it.second.size })

        val umpama = UmpamaRepository.load(context)
        assertTrue(umpama.isNotEmpty())
        assertTrue(umpama.all { it.pakpak.isNotBlank() && it.artiIndonesia.isNotBlank() })
        assertNotNull(PakpakContentRepository.getTodayUmpama(context))
    }

    @Test
    fun wordQuestEngineGeneratesAllFiveWorldsSafely() {
        listOf(
            QuestWorld.INTRODUCTION,
            QuestWorld.DAILY_LIFE,
            QuestWorld.NATURE_ANIMALS,
            QuestWorld.PAKPAK_CULTURE
        ).forEach { world ->
            for (level in 1..9) {
                val rounds = PakpakWordQuestEngine.createWorldLevelSession(
                    context = context,
                    level = level,
                    world = world,
                    roundCount = 5
                )
                assertEquals("Expected 5 rounds for ${world.name} lv$level", 5, rounds.size)
                assertTrue(rounds.all { it.tiles.isNotEmpty() && it.answerText.isNotBlank() })
            }
        }

        for (level in 1..10) {
            val master = PakpakWordQuestEngine.createMasterChoiceSession(
                context = context,
                level = level,
                roundCount = 5
            )
            assertEquals(5, master.size)
            assertTrue(master.all { q -> q.options.size == 4 && q.answerText in q.options })
        }
    }

    @Test
    fun cocokkanKataDeckManagerPicksUniqueMeaningsPerRound() {
        CocokkanKataDeckManager.clearHistory(context)
        val picked = CocokkanKataDeckManager.select(context, CocokkanKataData.pairs, 6)
        assertEquals(6, picked.size)
        val distinctMeanings = picked.map { it.indonesia.trim().lowercase() }.distinct()
        assertEquals(6, distinctMeanings.size)
    }

    @Test
    fun susunKalimatQuestionsHaveValidSentencesAndMeanings() {
        val questions = SusunKalimatData.load(context)
        assertEquals(114, questions.size)
        questions.forEach { q ->
            val tokens = q.sentence.trim().split(Regex("\\s+"))
            assertTrue(
                "Expected valid tokens for '${q.sentence}'",
                tokens.isNotEmpty() && tokens.first().isNotBlank()
            )
            assertFalse(q.meaning.isBlank())
        }
    }
}
