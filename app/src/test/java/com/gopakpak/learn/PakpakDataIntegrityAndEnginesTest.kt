package com.gopakpak.learn

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.gopakpak.learn.data.content.ConversationData
import com.gopakpak.learn.data.content.PakpakContentRepository
import com.gopakpak.learn.puzzle.PuzzleHintResult
import com.gopakpak.learn.puzzle.SlidingPuzzleEngine
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun cocokkanKataDeckManagerResetsCycleWithoutDeadlockAcrossExhaustedRounds() {
        CocokkanKataDeckManager.clearHistory(context)
        val subset = CocokkanKataData.pairs
            .distinctBy { it.indonesia.trim().lowercase() }
            .take(8)
        assertEquals(8, subset.size)

        // Request 5 pairs across 3 consecutive rounds (15 > 8 -> forces cycle reset and top-up)
        repeat(3) { round ->
            val picked = CocokkanKataDeckManager.select(context, subset, 5)
            assertEquals("Round $round must still yield 5 pairs", 5, picked.size)
            val distinctMeanings = picked.map { it.indonesia.trim().lowercase() }.distinct()
            assertEquals("Round $round meanings must be distinct", 5, distinctMeanings.size)
        }
    }

    @Test
    fun puzzleAStarSolverReturnsNullWhenSolvedAndSolvesMultiMoveBoardsCleanly() {
        val solved = listOf(0, 1, 2, 3, 4, 5, 6, 7, -1)
        assertEquals(PuzzleHintResult.AlreadySolved, SlidingPuzzleEngine.solveBestNextMove(solved, 3, 3))

        // 1 move away: empty at 7, tile 7 at 8 -> best move is index 8
        val oneAway = listOf(0, 1, 2, 3, 4, 5, 6, -1, 7)
        val oneAwayHint = SlidingPuzzleEngine.solveBestNextMove(oneAway, 3, 3) as? PuzzleHintResult.Move
        assertNotNull(oneAwayHint)
        assertEquals(8, oneAwayHint?.tilePos)

        // Multi-step scrambled solvable board (classic local-minimum corner rotation)
        var board = listOf(1, 2, -1, 0, 4, 5, 3, 6, 7)
        var steps = 0
        while (board != solved && steps < 25) {
            val hint = SlidingPuzzleEngine.solveBestNextMove(board, 3, 3) as? PuzzleHintResult.Move
            assertNotNull("Expected optimal hint move at step $steps", hint)
            val movePos = hint!!.tilePos
            val emptyIdx = board.indexOf(-1)
            val next = board.toMutableList()
            next[emptyIdx] = board[movePos]
            next[movePos] = -1
            board = next
            steps++
        }
        assertEquals("A* solver should reach solved state", solved, board)
        assertTrue("Expected optimal solution within 10 steps, took $steps", steps <= 10)
    }

    @Test
    fun wordQuestProgressRecordsAuthoritativeRoomResultEvenWhenPriorLevelSkipped() {
        val prefs = context.getSharedPreferences("gpl_word_quest_progress_v1", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val recorded = PakpakWordQuestProgress.recordLevelResult(
            context = context,
            world = QuestWorld.INTRODUCTION,
            level = 3,
            stars = 2,
            score = 260,
            enforceUnlockCheck = false
        )
        assertTrue(recorded)
        val saved = PakpakWordQuestProgress.getLevelProgress(context, QuestWorld.INTRODUCTION, 3)
        assertTrue(saved.completed)
        assertEquals(2, saved.bestStars)
        assertEquals(260, saved.bestScore)
    }

    @Test
    fun world4CultureJsonPreservesAuthenticOriginalEntryW4048Lobat() {
        val json = context.assets.open("wordquest/world4_budaya_pakpak.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val entries = JSONObject(json).getJSONArray("entries")
        var found = false
        for (i in 0 until entries.length()) {
            val item = entries.getJSONObject(i)
            if (item.optString("id") == "w4_048_lobat") {
                found = true
                assertFalse(item.optString("pakpak").isBlank())
                assertFalse(item.optString("indonesia").isBlank())
                break
            }
        }
        assertTrue("Entry w4_048_lobat must remain preserved intact", found)
    }
}
