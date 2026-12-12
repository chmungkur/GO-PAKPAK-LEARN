package com.gopakpak.learn

import com.gopakpak.learn.puzzle.PuzzleDifficultyPreset
import com.gopakpak.learn.puzzle.PuzzleHintResult
import com.gopakpak.learn.puzzle.SlidingPuzzleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureTimeMillis

class PuzzleAlgorithmsStressTest {

    private fun runAutoSolveSimulations(
        cols: Int,
        rows: Int,
        shuffleSteps: Int,
        trials: Int,
        maxMovesPerTrial: Int
    ) {
        var successes = 0
        var totalMoves = 0
        val elapsedMs = measureTimeMillis {
            for (trial in 1..trials) {
                var board = SlidingPuzzleEngine.generateSolvablePuzzle(
                    cols = cols,
                    rows = rows,
                    steps = shuffleSteps,
                    seed = trial * 97 + cols * 31 + rows * 17
                )
                assertTrue("Invalid board generated for ${cols}x$rows #$trial", SlidingPuzzleEngine.isValidBoard(board, cols, rows))
                assertTrue("Unsolvable board generated for ${cols}x$rows #$trial", SlidingPuzzleEngine.isSolvable(board, cols, rows))
                assertFalse("Already solved board generated for ${cols}x$rows #$trial", SlidingPuzzleEngine.isSolved(board, cols, rows))
                assertEquals(1, board.count { it == -1 })
                assertEquals(cols * rows, board.distinct().size)

                var moves = 0
                while (!SlidingPuzzleEngine.isSolved(board, cols, rows) && moves < maxMovesPerTrial) {
                    val hint = SlidingPuzzleEngine.solveBestNextMove(board, cols, rows)
                    assertTrue(
                        "Expected Move hint on ${cols}x$rows trial #$trial move #$moves, got $hint",
                        hint is PuzzleHintResult.Move
                    )
                    val move = hint as PuzzleHintResult.Move
                    assertTrue(
                        "Illegal move ${move.tilePos} on ${cols}x$rows",
                        SlidingPuzzleEngine.isLegalMove(board, move.tilePos, cols, rows)
                    )
                    val next = SlidingPuzzleEngine.applyMove(board, move.tilePos, cols, rows)
                    assertNotNull(next)
                    board = next!!
                    moves++
                }
                assertTrue(
                    "Solver failed to reach solved state on ${cols}x$rows trial #$trial within $maxMovesPerTrial moves",
                    SlidingPuzzleEngine.isSolved(board, cols, rows)
                )
                successes++
                totalMoves += moves
            }
        }
        println(
            "SIMULATION ${cols}x$rows: trials=$trials, success=$successes, failures=${trials - successes}, " +
                "avgMoves=${totalMoves / trials}, totalTimeMs=$elapsedMs"
        )
        assertEquals(trials, successes)
    }

    @Test
    fun slidingEngineSolvesAllStandardSizes3x3Through7x7InStressSimulations() {
        runAutoSolveSimulations(cols = 3, rows = 3, shuffleSteps = 26, trials = 40, maxMovesPerTrial = 40)
        runAutoSolveSimulations(cols = 4, rows = 4, shuffleSteps = 42, trials = 25, maxMovesPerTrial = 160)
        runAutoSolveSimulations(cols = 5, rows = 5, shuffleSteps = 70, trials = 20, maxMovesPerTrial = 320)
        runAutoSolveSimulations(cols = 6, rows = 6, shuffleSteps = 105, trials = 15, maxMovesPerTrial = 550)
        runAutoSolveSimulations(cols = 7, rows = 7, shuffleSteps = 145, trials = 12, maxMovesPerTrial = 900)
    }

    @Test
    fun slidingEngineSupportsCustomRectangularBoardsSafely() {
        runAutoSolveSimulations(cols = 3, rows = 4, shuffleSteps = 30, trials = 10, maxMovesPerTrial = 120)
        runAutoSolveSimulations(cols = 4, rows = 5, shuffleSteps = 50, trials = 10, maxMovesPerTrial = 240)
    }

    @Test
    fun slidingEngineRejectsUnsolvableDuplicateMissingAndDiagonalMoves() {
        // 3x3 unsolvable swap (tiles 6 and 7 swapped -> 1 inversion)
        val unsolvable3x3 = listOf(0, 1, 2, 3, 4, 5, 7, 6, -1)
        assertTrue(SlidingPuzzleEngine.isValidBoard(unsolvable3x3, 3))
        assertFalse(SlidingPuzzleEngine.isSolvable(unsolvable3x3, 3))
        assertEquals(PuzzleHintResult.InvalidOrUnsolvable, SlidingPuzzleEngine.solveBestNextMove(unsolvable3x3, 3))

        // 4x4 unsolvable swap (tiles 13 and 14 swapped -> even emptyRowFromBottom=1 + 1 inv = 2 mod 2 == 0)
        val unsolvable4x4 = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 13, -1)
        assertFalse(SlidingPuzzleEngine.isSolvable(unsolvable4x4, 4))
        assertEquals(PuzzleHintResult.InvalidOrUnsolvable, SlidingPuzzleEngine.solveBestNextMove(unsolvable4x4, 4))

        // Two empty spaces / duplicate / missing tile
        assertFalse(SlidingPuzzleEngine.isValidBoard(listOf(0, 1, 2, 3, 4, 5, 6, -1, -1), 3))
        assertFalse(SlidingPuzzleEngine.isValidBoard(listOf(0, 1, 2, 3, 4, 5, 6, 6, -1), 3))

        // Diagonal or jump moves must be rejected
        val solved = SlidingPuzzleEngine.solvedBoard(3)
        assertEquals(PuzzleHintResult.AlreadySolved, SlidingPuzzleEngine.solveBestNextMove(solved, 3))
        assertFalse(SlidingPuzzleEngine.isLegalMove(solved, 4, 3)) // diagonal to 8
        assertFalse(SlidingPuzzleEngine.isLegalMove(solved, 0, 3)) // jump to 8
        assertNull(SlidingPuzzleEngine.applyMove(solved, 4, 3))
    }

    @Test
    fun slidingEngineRecoversFromWrongMovesAndBackAndForthWithoutLooping() {
        PuzzleDifficultyPreset.entries.forEach { preset ->
            val n = preset.gridSize
            var board = SlidingPuzzleEngine.generateSolvablePuzzle(n, n, preset.shuffleMultiplier, seed = 404 + n)

            // Simulate player ignoring hints, making 6 random legal moves (including back-and-forth)
            val rng = kotlin.random.Random(99 + n)
            repeat(6) {
                val empty = board.indexOf(-1)
                val neighbors = SlidingPuzzleEngine.adjacentIndices(empty, n)
                val pick = neighbors[rng.nextInt(neighbors.size)]
                board = SlidingPuzzleEngine.applyMove(board, pick, n)!!
            }

            // Now follow solver from the deviated state all the way to solved
            var steps = 0
            val maxSteps = n * n * n * 4
            while (!SlidingPuzzleEngine.isSolved(board, n) && steps < maxSteps) {
                val hint = SlidingPuzzleEngine.solveBestNextMove(board, n)
                assertTrue("Expected recovery move for ${n}x$n at step $steps", hint is PuzzleHintResult.Move)
                board = SlidingPuzzleEngine.applyMove(board, (hint as PuzzleHintResult.Move).tilePos, n)!!
                steps++
            }
            assertTrue("Solver must recover ${n}x$n after deviated moves", SlidingPuzzleEngine.isSolved(board, n))
        }
    }

    @Test
    fun slidingEngineSolvesDeeplyScrambledAndTimeoutFallback4x4To7x7() {
        // Test 4x4 both with tight IDA* budget (forcing constructive fallback) and 250-step scramble
        for (trial in 1..15) {
            var board4 = SlidingPuzzleEngine.generateSolvablePuzzle(4, 4, steps = 250, seed = 7000 + trial)
            var steps = 0
            while (!SlidingPuzzleEngine.isSolved(board4, 4) && steps < 250) {
                val hint = SlidingPuzzleEngine.solveBestNextMove(board4, 4, 4, idaTimeLimitMs = 5L)
                assertTrue("Expected valid fallback/IDA move for 4x4 #$trial step $steps", hint is PuzzleHintResult.Move)
                board4 = SlidingPuzzleEngine.applyMove(board4, (hint as PuzzleHintResult.Move).tilePos, 4)!!
                steps++
            }
            assertTrue("4x4 deep scramble #$trial must reach solved state", SlidingPuzzleEngine.isSolved(board4, 4))
        }

        runAutoSolveSimulations(cols = 5, rows = 5, shuffleSteps = 220, trials = 15, maxMovesPerTrial = 450)
        runAutoSolveSimulations(cols = 6, rows = 6, shuffleSteps = 280, trials = 12, maxMovesPerTrial = 700)
        runAutoSolveSimulations(cols = 7, rows = 7, shuffleSteps = 350, trials = 10, maxMovesPerTrial = 1100)
    }

    @Test
    fun jigsawEngineHasComplementaryInterlockingEdgesNoEmptySlotAndSolves3x3To7x7AndCustom() {
        val configs = listOf(3 to 3, 4 to 4, 5 to 5, 6 to 6, 7 to 7, 3 to 5, 4 to 6)
        configs.forEach { (cols, rows) ->
            val total = cols * rows
            val topology = com.gopakpak.learn.puzzle.JigsawPuzzleEngine.buildTopology(cols, rows, seed = 42)
            assertEquals(total, topology.size)

            // Verify outer edges FLAT & inner touching edges complementary
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val shape = topology[r * cols + c]
                    if (r == 0) assertEquals(com.gopakpak.learn.puzzle.JigsawEdge.FLAT, shape.top)
                    if (r == rows - 1) assertEquals(com.gopakpak.learn.puzzle.JigsawEdge.FLAT, shape.bottom)
                    if (c == 0) assertEquals(com.gopakpak.learn.puzzle.JigsawEdge.FLAT, shape.left)
                    if (c == cols - 1) assertEquals(com.gopakpak.learn.puzzle.JigsawEdge.FLAT, shape.right)

                    if (c < cols - 1) {
                        val rightNeighbor = topology[r * cols + (c + 1)]
                        assertEquals(shape.right.opposite(), rightNeighbor.left)
                        assertFalse(shape.right == com.gopakpak.learn.puzzle.JigsawEdge.FLAT)
                    }
                    if (r < rows - 1) {
                        val bottomNeighbor = topology[(r + 1) * cols + c]
                        assertEquals(shape.bottom.opposite(), bottomNeighbor.top)
                        assertFalse(shape.bottom == com.gopakpak.learn.puzzle.JigsawEdge.FLAT)
                    }
                }
            }

            // Tray has ALL pieces (no empty space)
            val tray = com.gopakpak.learn.puzzle.JigsawPuzzleEngine.generateShuffledTray(cols, rows, seed = 99).toMutableList()
            assertEquals(total, tray.size)
            assertEquals((0 until total).toSet(), tray.toSet())

            val slots = MutableList<Int?>(total) { null }
            // Reject wrong slot placement
            val firstPiece = tray.first()
            val wrongSlot = if (firstPiece == 0) 1 else 0
            assertFalse(com.gopakpak.learn.puzzle.JigsawPuzzleEngine.canPlacePiece(slots, firstPiece, wrongSlot, cols, rows))

            // Solve completely using Jigsaw hints
            while (tray.isNotEmpty()) {
                val hint = com.gopakpak.learn.puzzle.JigsawPuzzleEngine.findBestHint(slots, tray, cols, rows)
                assertNotNull(hint)
                assertTrue(com.gopakpak.learn.puzzle.JigsawPuzzleEngine.canPlacePiece(slots, hint!!.pieceId, hint.targetSlot, cols, rows))
                slots[hint.targetSlot] = hint.pieceId
                tray.remove(hint.pieceId)
            }
            assertTrue(com.gopakpak.learn.puzzle.JigsawPuzzleEngine.isSolved(slots, cols, rows))
        }
    }
}
