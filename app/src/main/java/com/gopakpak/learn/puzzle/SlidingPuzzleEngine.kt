package com.gopakpak.learn.puzzle

import kotlin.math.abs
import kotlin.random.Random

enum class PuzzleMoveDirection(val arrow: String, val labelId: String) {
    UP("↑", "Geser ke atas"),
    DOWN("↓", "Geser ke bawah"),
    LEFT("←", "Geser ke kiri"),
    RIGHT("→", "Geser ke kanan")
}

sealed interface PuzzleHintResult {
    data class Move(
        val tilePos: Int,
        val emptyPos: Int,
        val direction: PuzzleMoveDirection
    ) : PuzzleHintResult

    data object AlreadySolved : PuzzleHintResult
    data object InvalidOrUnsolvable : PuzzleHintResult
    data object Unavailable : PuzzleHintResult
}

enum class PuzzleDifficultyPreset(
    val level: Int,
    val label: String,
    val gridSize: Int,
    val shuffleMultiplier: Int
) {
    GRID_3X3(level = 1, label = "3×3 (8 Keping)", gridSize = 3, shuffleMultiplier = 18),
    GRID_4X4(level = 2, label = "4×4 (15 Keping)", gridSize = 4, shuffleMultiplier = 42),
    GRID_5X5(level = 3, label = "5×5 (24 Keping)", gridSize = 5, shuffleMultiplier = 70),
    GRID_6X6(level = 4, label = "6×6 (35 Keping)", gridSize = 6, shuffleMultiplier = 105),
    GRID_7X7(level = 5, label = "7×7 (48 Keping)", gridSize = 7, shuffleMultiplier = 145)
}

object SlidingPuzzleEngine {

    fun solvedBoard(cols: Int, rows: Int = cols): List<Int> {
        require(cols >= 2 && rows >= 2) { "Ukuran papan minimal 2x2" }
        val total = cols * rows
        return List(total) { idx -> if (idx == total - 1) -1 else idx }
    }

    fun isSolved(board: List<Int>, cols: Int, rows: Int = cols): Boolean {
        val total = cols * rows
        if (board.size != total) return false
        for (i in 0 until total - 1) {
            if (board[i] != i) return false
        }
        return board[total - 1] == -1
    }

    fun isValidBoard(board: List<Int>, cols: Int, rows: Int = cols): Boolean {
        if (cols < 2 || rows < 2) return false
        val total = cols * rows
        if (board.size != total) return false
        var emptyCount = 0
        val seen = BooleanArray(total - 1)
        for (value in board) {
            if (value == -1) {
                emptyCount++
                if (emptyCount > 1) return false
            } else if (value in 0 until total - 1) {
                if (seen[value]) return false
                seen[value] = true
            } else {
                return false
            }
        }
        return emptyCount == 1
    }

    fun adjacentIndices(pos: Int, cols: Int, rows: Int = cols): List<Int> {
        if (pos !in 0 until cols * rows) return emptyList()
        val r = pos / cols
        val c = pos % cols
        return buildList(4) {
            if (r > 0) add((r - 1) * cols + c)
            if (r < rows - 1) add((r + 1) * cols + c)
            if (c > 0) add(r * cols + (c - 1))
            if (c < cols - 1) add(r * cols + (c + 1))
        }
    }

    fun isLegalMove(board: List<Int>, tilePos: Int, cols: Int, rows: Int = cols): Boolean {
        if (!isValidBoard(board, cols, rows)) return false
        if (tilePos !in board.indices || board[tilePos] == -1) return false
        val emptyIdx = board.indexOf(-1)
        val tr = tilePos / cols
        val tc = tilePos % cols
        val er = emptyIdx / cols
        val ec = emptyIdx % cols
        return abs(tr - er) + abs(tc - ec) == 1
    }

    fun applyMove(board: List<Int>, tilePos: Int, cols: Int, rows: Int = cols): List<Int>? {
        if (!isLegalMove(board, tilePos, cols, rows)) return null
        val emptyIdx = board.indexOf(-1)
        return board.toMutableList().apply {
            this[emptyIdx] = this[tilePos]
            this[tilePos] = -1
        }
    }

    fun moveDirection(tilePos: Int, emptyPos: Int, cols: Int): PuzzleMoveDirection {
        val tr = tilePos / cols
        val tc = tilePos % cols
        val er = emptyPos / cols
        val ec = emptyPos % cols
        return when {
            er < tr -> PuzzleMoveDirection.UP
            er > tr -> PuzzleMoveDirection.DOWN
            ec < tc -> PuzzleMoveDirection.LEFT
            else -> PuzzleMoveDirection.RIGHT
        }
    }

    fun countInversions(board: List<Int>): Int {
        var inversions = 0
        for (i in board.indices) {
            val a = board[i]
            if (a < 0) continue
            for (j in i + 1 until board.size) {
                val b = board[j]
                if (b >= 0 && a > b) inversions++
            }
        }
        return inversions
    }

    fun isSolvable(board: List<Int>, cols: Int, rows: Int = cols): Boolean {
        if (!isValidBoard(board, cols, rows)) return false
        val emptyIdx = board.indexOf(-1)
        val inversions = countInversions(board)
        return if (cols % 2 == 1) {
            inversions % 2 == 0
        } else {
            val emptyRowFromBottom = rows - (emptyIdx / cols)
            (inversions + emptyRowFromBottom) % 2 == 1
        }
    }

    fun manhattanDistance(board: List<Int>, cols: Int): Int {
        var sum = 0
        for (idx in board.indices) {
            val v = board[idx]
            if (v >= 0) {
                sum += abs(idx / cols - v / cols) + abs(idx % cols - v % cols)
            }
        }
        return sum
    }

    fun linearConflictDistance(board: List<Int>, cols: Int, rows: Int = cols): Int {
        var dist = manhattanDistance(board, cols)
        // Row conflicts
        for (r in 0 until rows) {
            val rowBase = r * cols
            for (c1 in 0 until cols) {
                val v1 = board[rowBase + c1]
                if (v1 < 0 || v1 / cols != r) continue
                val goalC1 = v1 % cols
                for (c2 in c1 + 1 until cols) {
                    val v2 = board[rowBase + c2]
                    if (v2 < 0 || v2 / cols != r) continue
                    val goalC2 = v2 % cols
                    if (goalC1 > goalC2) dist += 2
                }
            }
        }
        // Column conflicts
        for (c in 0 until cols) {
            for (r1 in 0 until rows) {
                val v1 = board[r1 * cols + c]
                if (v1 < 0 || v1 % cols != c) continue
                val goalR1 = v1 / cols
                for (r2 in r1 + 1 until rows) {
                    val v2 = board[r2 * cols + c]
                    if (v2 < 0 || v2 % cols != c) continue
                    val goalR2 = v2 / cols
                    if (goalR1 > goalR2) dist += 2
                }
            }
        }
        return dist
    }

    fun generateSolvablePuzzle(
        cols: Int,
        rows: Int = cols,
        steps: Int,
        seed: Int
    ): List<Int> {
        require(cols >= 2 && rows >= 2) { "Ukuran papan minimal 2x2" }
        val targetSteps = steps.coerceAtLeast(cols * 2)
        val minRequiredManhattan = when {
            cols * rows <= 9 -> minOf(maxOf(4, targetSteps / 2), 12)
            else -> minOf(maxOf(cols * 2, targetSteps / 3), cols * rows)
        }

        val board = solvedBoard(cols, rows).toMutableList()
        val rng = Random(seed.toLong() * 7919L + cols * 131L + rows * 37L + steps)
        var emptyIdx = board.lastIndex
        var prevEmpty = -1

        fun stepOnce() {
            val neighbors = adjacentIndices(emptyIdx, cols, rows).filter { it != prevEmpty }
            val candidates = neighbors.ifEmpty { adjacentIndices(emptyIdx, cols, rows) }
            val next = candidates[rng.nextInt(candidates.size)]
            board[emptyIdx] = board[next]
            board[next] = -1
            prevEmpty = emptyIdx
            emptyIdx = next
        }

        repeat(targetSteps) { stepOnce() }

        var extraWalks = 0
        val maxExtraWalks = cols * rows * 4
        while ((isSolved(board, cols, rows) || manhattanDistance(board, cols) < minRequiredManhattan) &&
            extraWalks < maxExtraWalks
        ) {
            stepOnce()
            extraWalks++
        }

        if (isSolved(board, cols, rows)) {
            stepOnce()
        }

        val result = board.toList()
        check(isSolvable(result, cols, rows)) { "Generated board failed solvability invariant" }
        return result
    }

    fun solveBestNextMove(
        board: List<Int>,
        cols: Int,
        rows: Int = cols,
        idaTimeLimitMs: Long = 220L
    ): PuzzleHintResult {
        if (!isValidBoard(board, cols, rows) || !isSolvable(board, cols, rows)) {
            return PuzzleHintResult.InvalidOrUnsolvable
        }
        if (isSolved(board, cols, rows)) {
            return PuzzleHintResult.AlreadySolved
        }

        val emptyIdx = board.indexOf(-1)
        val total = cols * rows

        val tilePos: Int? = when {
            total <= 9 -> solveSmallAStar(board, cols, rows)
            cols == 4 && rows == 4 -> {
                solve4x4IdaStar(board, idaTimeLimitMs)
                    ?: solveConstructiveFirstMove(board, cols, rows)
            }
            else -> solveConstructiveFirstMove(board, cols, rows)
        }

        if (tilePos == null || !isLegalMove(board, tilePos, cols, rows)) {
            return PuzzleHintResult.Unavailable
        }
        return PuzzleHintResult.Move(
            tilePos = tilePos,
            emptyPos = emptyIdx,
            direction = moveDirection(tilePos, emptyIdx, cols)
        )
    }

    private data class BoardKey(val tiles: IntArray) {
        private val hash = tiles.contentHashCode()
        override fun equals(other: Any?): Boolean = other is BoardKey && tiles.contentEquals(other.tiles)
        override fun hashCode(): Int = hash
    }

    private data class SmallSearchNode(
        val f: Int,
        val g: Int,
        val emptyIdx: Int,
        val firstMovePos: Int,
        val state: IntArray,
        val key: BoardKey
    )

    private fun solveSmallAStar(
        board: List<Int>,
        cols: Int,
        rows: Int,
        isGoalCell: ((IntArray) -> Boolean)? = null
    ): Int? {
        val total = cols * rows
        val initial = board.toIntArray()
        val emptyIdx = initial.indexOf(-1)
        if (emptyIdx < 0) return null

        fun isGoal(state: IntArray): Boolean {
            if (isGoalCell != null) return isGoalCell(state)
            for (i in 0 until total - 1) {
                if (state[i] != i) return false
            }
            return state[total - 1] == -1
        }

        if (isGoal(initial)) return null

        fun heuristic(state: IntArray): Int {
            var dist = 0
            for (idx in 0 until total) {
                val v = state[idx]
                if (v >= 0) {
                    dist += abs(idx / cols - v / cols) + abs(idx % cols - v % cols)
                }
            }
            for (r in 0 until rows) {
                val base = r * cols
                for (c1 in 0 until cols) {
                    val v1 = state[base + c1]
                    if (v1 < 0 || v1 / cols != r) continue
                    for (c2 in c1 + 1 until cols) {
                        val v2 = state[base + c2]
                        if (v2 < 0 || v2 / cols != r) continue
                        if (v1 % cols > v2 % cols) dist += 2
                    }
                }
            }
            for (c in 0 until cols) {
                for (r1 in 0 until rows) {
                    val v1 = state[r1 * cols + c]
                    if (v1 < 0 || v1 % cols != c) continue
                    for (r2 in r1 + 1 until rows) {
                        val v2 = state[r2 * cols + c]
                        if (v2 < 0 || v2 % cols != c) continue
                        if (v1 / cols > v2 / cols) dist += 2
                    }
                }
            }
            return dist
        }

        val pq = java.util.PriorityQueue<SmallSearchNode>(compareBy<SmallSearchNode> { it.f }.thenBy { it.g })
        val bestG = HashMap<BoardKey, Int>(1024)
        bestG[BoardKey(initial)] = 0

        for (neighborPos in adjacentIndices(emptyIdx, cols, rows)) {
            val next = initial.copyOf()
            next[emptyIdx] = next[neighborPos]
            next[neighborPos] = -1
            if (isGoal(next)) return neighborPos
            val key = BoardKey(next)
            bestG[key] = 1
            pq.add(
                SmallSearchNode(
                    f = 1 + heuristic(next),
                    g = 1,
                    emptyIdx = neighborPos,
                    firstMovePos = neighborPos,
                    state = next,
                    key = key
                )
            )
        }

        var expansions = 0
        while (pq.isNotEmpty() && expansions < 120_000) {
            val cur = pq.poll() ?: break
            if (cur.g > (bestG[cur.key] ?: Int.MAX_VALUE)) continue
            if (isGoal(cur.state)) return cur.firstMovePos
            expansions++

            for (neighborPos in adjacentIndices(cur.emptyIdx, cols, rows)) {
                val next = cur.state.copyOf()
                next[cur.emptyIdx] = next[neighborPos]
                next[neighborPos] = -1
                if (isGoal(next)) return cur.firstMovePos
                val key = BoardKey(next)
                val nextG = cur.g + 1
                if (nextG < (bestG[key] ?: Int.MAX_VALUE)) {
                    bestG[key] = nextG
                    pq.add(
                        SmallSearchNode(
                            f = nextG + heuristic(next),
                            g = nextG,
                            emptyIdx = neighborPos,
                            firstMovePos = cur.firstMovePos,
                            state = next,
                            key = key
                        )
                    )
                }
            }
        }
        return null
    }

    private fun solve4x4IdaStar(board: List<Int>, timeLimitMs: Long): Int? {
        val cols = 4
        val rows = 4
        val state = board.toIntArray()
        val emptyIdx = state.indexOf(-1)
        if (emptyIdx < 0) return null

        val deadlineNs = System.nanoTime() + timeLimitMs * 1_000_000L
        var timedOut = false
        var nodesVisited = 0

        fun h(arr: IntArray): Int {
            var d = 0
            for (idx in 0 until 16) {
                val v = arr[idx]
                if (v >= 0) d += abs(idx / 4 - v / 4) + abs(idx % 4 - v % 4)
            }
            for (r in 0 until 4) {
                val base = r * 4
                for (c1 in 0 until 4) {
                    val v1 = arr[base + c1]
                    if (v1 < 0 || v1 / 4 != r) continue
                    for (c2 in c1 + 1 until 4) {
                        val v2 = arr[base + c2]
                        if (v2 < 0 || v2 / 4 != r) continue
                        if (v1 % 4 > v2 % 4) d += 2
                    }
                }
            }
            for (c in 0 until 4) {
                for (r1 in 0 until 4) {
                    val v1 = arr[r1 * 4 + c]
                    if (v1 < 0 || v1 % 4 != c) continue
                    for (r2 in r1 + 1 until 4) {
                        val v2 = arr[r2 * 4 + c]
                        if (v2 < 0 || v2 % 4 != c) continue
                        if (v1 / 4 > v2 / 4) d += 2
                    }
                }
            }
            return d
        }

        fun isGoal(arr: IntArray): Boolean {
            for (i in 0 until 15) if (arr[i] != i) return false
            return arr[15] == -1
        }

        var foundFirstMove: Int? = null

        fun dfs(g: Int, bound: Int, empty: Int, prevEmpty: Int, firstMove: Int): Int {
            nodesVisited++
            if ((nodesVisited and 2047) == 0 && System.nanoTime() > deadlineNs) {
                timedOut = true
                return Int.MAX_VALUE
            }
            val f = g + h(state)
            if (f > bound) return f
            if (isGoal(state)) {
                foundFirstMove = firstMove
                return -1
            }

            var minNextBound = Int.MAX_VALUE
            val er = empty / cols
            val ec = empty % cols
            val neighbors = buildList(4) {
                if (er > 0) add((er - 1) * cols + ec)
                if (er < rows - 1) add((er + 1) * cols + ec)
                if (ec > 0) add(er * cols + (ec - 1))
                if (ec < cols - 1) add(er * cols + (ec + 1))
            }

            for (nextPos in neighbors) {
                if (nextPos == prevEmpty) continue
                val tile = state[nextPos]
                state[empty] = tile
                state[nextPos] = -1
                val res = dfs(
                    g = g + 1,
                    bound = bound,
                    empty = nextPos,
                    prevEmpty = empty,
                    firstMove = if (g == 0) nextPos else firstMove
                )
                state[nextPos] = tile
                state[empty] = -1

                if (res == -1) return -1
                if (timedOut) return Int.MAX_VALUE
                if (res < minNextBound) minNextBound = res
            }
            return minNextBound
        }

        var bound = h(state)
        while (!timedOut) {
            val next = dfs(0, bound, emptyIdx, -1, -1)
            if (next == -1) return foundFirstMove
            if (next == Int.MAX_VALUE || timedOut) return null
            bound = next
        }
        return null
    }

    /**
     * Constructive Layer-by-Layer (Fringe Reduction) + Optimal 3x3 End-Game solver.
     * Deterministically peels completed top rows and left columns down to a 3x3 bottom-right
     * sub-board, never producing local-minimum loops.
     */
    private fun solveConstructiveFirstMove(board: List<Int>, cols: Int, rows: Int): Int? {
        val total = cols * rows
        val locked = BooleanArray(total)
        var top = 0
        var left = 0

        while ((rows - top) > 3 || (cols - left) > 3) {
            val remRows = rows - top
            val remCols = cols - left

            if (remRows >= remCols && remRows > 3) {
                val r = top
                val rowSolved = (left until cols).all { c ->
                    val idx = r * cols + c
                    board[idx] == idx
                }
                if (rowSolved) {
                    for (c in left until cols) locked[r * cols + c] = true
                    top++
                    continue
                }

                // Lock already-solved prefix up to cols - 3
                var firstUnsolvedCol = -1
                for (c in left until cols - 2) {
                    val idx = r * cols + c
                    if (board[idx] == idx) {
                        locked[idx] = true
                    } else {
                        firstUnsolvedCol = c
                        break
                    }
                }

                return if (firstUnsolvedCol != -1) {
                    val goalIdx = r * cols + firstUnsolvedCol
                    findFirstMoveForSingleTile(board, cols, rows, locked, tileId = goalIdx, goalPos = goalIdx)
                } else {
                    val goalA = r * cols + (cols - 2)
                    val goalB = r * cols + (cols - 1)
                    findFirstMoveForTilePair(board, cols, rows, locked, goalA, goalA, goalB, goalB)
                }
            } else {
                val c = left
                val colSolved = (top until rows).all { r ->
                    val idx = r * cols + c
                    board[idx] == idx
                }
                if (colSolved) {
                    for (r in top until rows) locked[r * cols + c] = true
                    left++
                    continue
                }

                var firstUnsolvedRow = -1
                for (r in top until rows - 2) {
                    val idx = r * cols + c
                    if (board[idx] == idx) {
                        locked[idx] = true
                    } else {
                        firstUnsolvedRow = r
                        break
                    }
                }

                return if (firstUnsolvedRow != -1) {
                    val goalIdx = firstUnsolvedRow * cols + c
                    findFirstMoveForSingleTile(board, cols, rows, locked, tileId = goalIdx, goalPos = goalIdx)
                } else {
                    val goalA = (rows - 2) * cols + c
                    val goalB = (rows - 1) * cols + c
                    findFirstMoveForTilePair(board, cols, rows, locked, goalA, goalA, goalB, goalB)
                }
            }
        }

        // Remaining subgrid is exactly 3x3 at [top..rows-1, left..cols-1]
        val subBoard = MutableList(9) { -1 }
        val globalToSubTile = HashMap<Int, Int>(9)
        val subToGlobalPos = IntArray(9)
        for (sr in 0 until 3) {
            for (sc in 0 until 3) {
                val gr = top + sr
                val gc = left + sc
                val globalPos = gr * cols + gc
                val subPos = sr * 3 + sc
                subToGlobalPos[subPos] = globalPos
                if (subPos < 8) {
                    globalToSubTile[globalPos] = subPos
                }
            }
        }
        for (subPos in 0 until 9) {
            val v = board[subToGlobalPos[subPos]]
            subBoard[subPos] = if (v == -1) -1 else (globalToSubTile[v] ?: return null)
        }
        val subMove = solveSmallAStar(subBoard, 3, 3) ?: return null
        return subToGlobalPos[subMove]
    }

    private data class SingleTileNode(
        val f: Int,
        val g: Int,
        val tilePos: Int,
        val emptyPos: Int,
        val firstMovePos: Int
    )

    private fun findFirstMoveForSingleTile(
        board: List<Int>,
        cols: Int,
        rows: Int,
        locked: BooleanArray,
        tileId: Int,
        goalPos: Int
    ): Int? {
        val startTilePos = board.indexOf(tileId)
        val startEmptyPos = board.indexOf(-1)
        if (startTilePos < 0 || startEmptyPos < 0) return null
        if (startTilePos == goalPos) return null

        val total = cols * rows
        fun h(tPos: Int, ePos: Int): Int {
            val dt = abs(tPos / cols - goalPos / cols) + abs(tPos % cols - goalPos % cols)
            val de = abs(ePos / cols - tPos / cols) + abs(ePos % cols - tPos % cols)
            return dt * 5 + (de - 1).coerceAtLeast(0)
        }

        val bestG = IntArray(total * total) { Int.MAX_VALUE }
        val pq = java.util.PriorityQueue<SingleTileNode>(compareBy<SingleTileNode> { it.f }.thenBy { it.g })
        bestG[startTilePos * total + startEmptyPos] = 0

        for (nPos in adjacentIndices(startEmptyPos, cols, rows)) {
            if (locked[nPos]) continue
            val nextTilePos = if (nPos == startTilePos) startEmptyPos else startTilePos
            if (nextTilePos == goalPos) return nPos
            val stateIdx = nextTilePos * total + nPos
            bestG[stateIdx] = 1
            pq.add(SingleTileNode(1 + h(nextTilePos, nPos), 1, nextTilePos, nPos, nPos))
        }

        while (pq.isNotEmpty()) {
            val cur = pq.poll() ?: break
            val curIdx = cur.tilePos * total + cur.emptyPos
            if (cur.g > bestG[curIdx]) continue
            if (cur.tilePos == goalPos) return cur.firstMovePos

            for (nPos in adjacentIndices(cur.emptyPos, cols, rows)) {
                if (locked[nPos]) continue
                val nextTilePos = if (nPos == cur.tilePos) cur.emptyPos else cur.tilePos
                if (nextTilePos == goalPos) return cur.firstMovePos
                val nextG = cur.g + 1
                val nextIdx = nextTilePos * total + nPos
                if (nextG < bestG[nextIdx]) {
                    bestG[nextIdx] = nextG
                    pq.add(SingleTileNode(nextG + h(nextTilePos, nPos), nextG, nextTilePos, nPos, cur.firstMovePos))
                }
            }
        }
        return null
    }

    private data class PairTileNode(
        val f: Int,
        val g: Int,
        val posA: Int,
        val posB: Int,
        val emptyPos: Int,
        val firstMovePos: Int
    )

    private fun findFirstMoveForTilePair(
        board: List<Int>,
        cols: Int,
        rows: Int,
        locked: BooleanArray,
        tileA: Int,
        goalA: Int,
        tileB: Int,
        goalB: Int
    ): Int? {
        val startA = board.indexOf(tileA)
        val startB = board.indexOf(tileB)
        val startEmpty = board.indexOf(-1)
        if (startA < 0 || startB < 0 || startEmpty < 0) return null
        if (startA == goalA && startB == goalB) return null

        val total = cols * rows
        fun pack(a: Int, b: Int, e: Int): Int = ((a * total) + b) * total + e

        fun dist(p1: Int, p2: Int): Int = abs(p1 / cols - p2 / cols) + abs(p1 % cols - p2 % cols)

        fun h(a: Int, b: Int, e: Int): Int {
            val da = dist(a, goalA)
            val db = dist(b, goalB)
            val toActive = minOf(
                if (a != goalA) dist(e, a) else Int.MAX_VALUE / 2,
                if (b != goalB) dist(e, b) else Int.MAX_VALUE / 2
            ).let { if (it >= Int.MAX_VALUE / 4) 0 else (it - 1).coerceAtLeast(0) }
            return (da + db) * 4 + toActive
        }

        val bestG = HashMap<Int, Int>(2048)
        val pq = java.util.PriorityQueue<PairTileNode>(compareBy<PairTileNode> { it.f }.thenBy { it.g })
        bestG[pack(startA, startB, startEmpty)] = 0

        for (nPos in adjacentIndices(startEmpty, cols, rows)) {
            if (locked[nPos]) continue
            val nextA = if (nPos == startA) startEmpty else startA
            val nextB = if (nPos == startB) startEmpty else startB
            if (nextA == goalA && nextB == goalB) return nPos
            val key = pack(nextA, nextB, nPos)
            bestG[key] = 1
            pq.add(PairTileNode(1 + h(nextA, nextB, nPos), 1, nextA, nextB, nPos, nPos))
        }

        var expansions = 0
        while (pq.isNotEmpty() && expansions < 150_000) {
            val cur = pq.poll() ?: break
            val curKey = pack(cur.posA, cur.posB, cur.emptyPos)
            if (cur.g > (bestG[curKey] ?: Int.MAX_VALUE)) continue
            if (cur.posA == goalA && cur.posB == goalB) return cur.firstMovePos
            expansions++

            for (nPos in adjacentIndices(cur.emptyPos, cols, rows)) {
                if (locked[nPos]) continue
                val nextA = if (nPos == cur.posA) cur.emptyPos else cur.posA
                val nextB = if (nPos == cur.posB) cur.emptyPos else cur.posB
                if (nextA == goalA && nextB == goalB) return cur.firstMovePos
                val nextG = cur.g + 1
                val nextKey = pack(nextA, nextB, nPos)
                if (nextG < (bestG[nextKey] ?: Int.MAX_VALUE)) {
                    bestG[nextKey] = nextG
                    pq.add(
                        PairTileNode(
                            f = nextG + h(nextA, nextB, nPos),
                            g = nextG,
                            posA = nextA,
                            posB = nextB,
                            emptyPos = nPos,
                            firstMovePos = cur.firstMovePos
                        )
                    )
                }
            }
        }
        return null
    }
}
