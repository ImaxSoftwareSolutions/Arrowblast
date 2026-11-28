package com.arrowkiller.game

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

data class LevelData(
    val levelNumber: Int,
    val width: Int,
    val height: Int,
    val mask: Set<Point>,
    val arrows: List<Arrow>,
    val shapeName: String,
    val isBossLevel: Boolean = false
)

object LevelGenerator {
    const val GENERATOR_VERSION = 4

    private val silhouettes = listOf(
        "Heart", "Circle", "Star", "Diamond", "House",
        "Crown", "Rocket", "Butterfly", "Tree", "Fish",
        "Anchor", "Key", "Trophy", "Balloon", "Apple",
        "Cat", "Moon", "Flower", "Shield", "Cupcake"
    )

    fun generateLevel(levelNumber: Int): LevelData {
        val isBoss = levelNumber % 25 == 0
        val baseGrid = when {
            levelNumber == 1 -> 9
            levelNumber == 2 -> 10
            levelNumber == 3 -> 11
            levelNumber <= 5 -> 12
            levelNumber <= 10 -> 14
            else -> (14 + (levelNumber - 10) / 3).coerceAtMost(26)
        }
        val gridSize = if (isBoss) (baseGrid + 4).coerceAtMost(28) else baseGrid
        val shapeName = silhouettes[(levelNumber - 1) % silhouettes.size]
        val mask = createConnectedMask(gridSize, gridSize, shapeName)

        val minLen = when {
            levelNumber <= 2 -> 3
            levelNumber <= 8 -> 3
            else -> 4
        }
        val maxLen = when {
            levelNumber == 1 -> 5
            levelNumber <= 3 -> 6
            levelNumber <= 7 -> 8
            else -> (8 + levelNumber / 3).coerceAtMost(22)
        }
        val turnChance = when {
            levelNumber == 1 -> 0.48f
            levelNumber <= 5 -> 0.55f
            else -> (0.55f + levelNumber * 0.004f).coerceAtMost(0.72f)
        }
        val targetBlocked = when {
            levelNumber == 1 -> 0.62f
            levelNumber <= 4 -> 0.72f
            levelNumber <= 10 -> 0.78f
            else -> 0.84f
        }

        var bestArrows: List<Arrow>? = null
        var bestScore = Float.NEGATIVE_INFINITY

        val maxAttempts = 36
        for (attempt in 0 until maxAttempts) {
            val seed = (levelNumber * 1009L + GENERATOR_VERSION * 7919L + attempt * 313L)
            val random = Random(seed)

            val candidate = buildReverseLayeredArrows(
                mask = mask,
                width = gridSize,
                height = gridSize,
                minLen = minLen,
                maxLen = maxLen,
                turnChance = turnChance,
                random = random
            )

            val report = PuzzleSolver.solveGreedy(candidate, gridSize, gridSize)
            if (!report.solvable || report.singleCellCount > 0 || report.selfBlockingCount > 0) {
                continue
            }

            val usedCells = candidate.sumOf { it.cells.size }
            val coverage = usedCells.toFloat() / mask.size.coerceAtLeast(1)
            val score = coverage * 90f +
                report.blockedRatio * 150f +
                report.dependencyDepth * 4f -
                abs(report.freeAtStart - 3) * 6f

            if (score > bestScore) {
                bestScore = score
                bestArrows = candidate
            }

            if (coverage >= 0.88f &&
                report.blockedRatio >= targetBlocked &&
                report.freeAtStart in 1..4 &&
                report.dependencyDepth >= if (levelNumber == 1) 4 else 6
            ) {
                bestArrows = candidate
                break
            }
        }

        val finalArrows = bestArrows ?: buildGuaranteedFallbackBoard(mask, gridSize, gridSize, levelNumber)
        val actualMask = finalArrows.flatMap { it.cells }.toSet()

        return LevelData(
            levelNumber = levelNumber,
            width = gridSize,
            height = gridSize,
            mask = actualMask,
            arrows = finalArrows,
            shapeName = shapeName,
            isBossLevel = isBoss
        )
    }

    /**
     * Reverse-peeling construction:
     * Places arrows P_1, P_2, ..., P_m from the INNERMOST (last-to-exit) outward.
     * When placing P_j, its exit ray must NEVER intersect any cell of P_1..P_{j-1} (occupied)
     * or itself. It IS encouraged to cross unassigned cells so later outer arrows block it ("1 ke andar 1").
     * Thus P_m -> P_{m-1} -> ... -> P_1 is mathematically guaranteed solvable with zero deadlocks.
     */
    private fun buildReverseLayeredArrows(
        mask: Set<Point>,
        width: Int,
        height: Int,
        minLen: Int,
        maxLen: Int,
        turnChance: Float,
        random: Random
    ): List<Arrow> {
        val unassigned = mask.toMutableSet()
        val occupied = mutableSetOf<Point>()
        val placed = mutableListOf<Arrow>()
        val blockedStarts = mutableSetOf<Point>()
        val pendingRayCells = mutableSetOf<Point>()
        var arrowId = 1
        val cx = (width - 1) / 2.0
        val cy = (height - 1) / 2.0

        while (unassigned.isNotEmpty()) {
            val candidates = unassigned.filter { it !in blockedStarts }
            if (candidates.isEmpty()) break

            val startCell = if (occupied.isEmpty()) {
                candidates.minByOrNull { hypot(it.x - cx, it.y - cy) } ?: candidates.first()
            } else {
                // Prefer unassigned cells that lie on an earlier arrow's exit ray OR touch occupied in a spiral
                val rayFrontier = candidates.filter { it in pendingRayCells }
                val adjFrontier = candidates.filter { pt -> Direction.entries.any { (pt + it) in occupied } }
                val pool = when {
                    rayFrontier.isNotEmpty() -> rayFrontier
                    adjFrontier.isNotEmpty() -> adjFrontier
                    else -> candidates
                }
                pool.minByOrNull { pt ->
                    val dist = hypot(pt.x - cx, pt.y - cy)
                    val angle = atan2(pt.y - cy, pt.x - cx) // clockwise ordering breaks ties cleanly
                    dist * 1.4 + angle * 0.35 + random.nextDouble(0.0, 0.7)
                } ?: pool.first()
            }

            val walk = growWindingWalk(
                start = startCell,
                unassigned = unassigned,
                occupied = occupied,
                targetLen = random.nextInt(minLen, maxLen + 1),
                turnChance = turnChance,
                random = random
            )

            var chosen: Pair<List<Point>, Direction>? = null
            if (walk.size >= 2) {
                for (len in walk.size downTo 2) {
                    val sub = walk.subList(0, len)
                    val bestOrient = pickBestValidOrientation(sub, occupied, unassigned, width, height, random)
                    if (bestOrient != null) {
                        chosen = bestOrient
                        break
                    }
                }
            }

            if (chosen != null) {
                val (cells, headDir) = chosen
                val colorIndex = pickNonClashingColor(cells, placed, random)
                val newArrow = Arrow(
                    id = arrowId++,
                    colorIndex = colorIndex,
                    cells = cells,
                    headDirection = headDir
                )
                placed.add(newArrow)
                occupied.addAll(cells)
                unassigned.removeAll(cells.toSet())
                pendingRayCells.removeAll(cells.toSet())
                for (rayPt in PuzzleSolver.computeExitRay(newArrow, width, height)) {
                    if (rayPt in unassigned) pendingRayCells.add(rayPt)
                }
                blockedStarts.clear()
            } else {
                blockedStarts.add(startCell)
            }
        }

        // Try absorbing any remaining isolated 1-cell specks onto tails of existing arrows safely
        if (unassigned.isNotEmpty() && placed.isNotEmpty()) {
            val leftover = unassigned.toList()
            for (pt in leftover) {
                for (idx in placed.indices) {
                    val arrow = placed[idx]
                    val tail = arrow.cells.first()
                    if (abs(pt.x - tail.x) + abs(pt.y - tail.y) == 1) {
                        val extended = listOf(pt) + arrow.cells
                        val updatedArrow = arrow.copy(cells = extended)
                        if (!PuzzleSolver.hasSelfCollision(updatedArrow, width, height)) {
                            val testList = placed.toMutableList()
                            testList[idx] = updatedArrow
                            if (PuzzleSolver.solveGreedy(testList, width, height).solvable) {
                                placed[idx] = updatedArrow
                                unassigned.remove(pt)
                                break
                            }
                        }
                    }
                }
            }
        }

        return placed
    }

    private fun growWindingWalk(
        start: Point,
        unassigned: Set<Point>,
        occupied: Set<Point>,
        targetLen: Int,
        turnChance: Float,
        random: Random
    ): List<Point> {
        val path = mutableListOf(start)
        val visited = hashSetOf(start)
        var current = start
        var lastDir: Direction? = null

        for (step in 1 until targetLen) {
            val validDirs = Direction.entries.filter { dir ->
                val nxt = current + dir
                nxt in unassigned && nxt !in visited
            }
            if (validDirs.isEmpty()) break

            val dir = if (lastDir != null && lastDir in validDirs && random.nextFloat() > turnChance) {
                lastDir
            } else {
                // Prefer moves adjacent to occupied (wraps snugly around inner arrows) and avoiding dead-end pockets
                validDirs.maxByOrNull { d ->
                    val nxt = current + d
                    val adjOccupied = Direction.entries.count { (nxt + it) in occupied }
                    val adjVisited = Direction.entries.count { (nxt + it) in visited }
                    val freeAfter = Direction.entries.count { (nxt + it) in unassigned && (nxt + it) !in visited }
                    val ahead = nxt + d
                    val aheadUnassigned = if (ahead in unassigned && ahead !in visited) 1.5 else 0.0
                    adjOccupied * 3.0 + adjVisited * 0.6 + aheadUnassigned + (if (freeAfter == 0) -2.5 else 0.5) + random.nextDouble(0.0, 1.8)
                } ?: validDirs.first()
            }

            val nxt = current + dir
            path.add(nxt)
            visited.add(nxt)
            current = nxt
            lastDir = dir
        }
        return path
    }

    private fun pickBestValidOrientation(
        path: List<Point>,
        occupied: Set<Point>,
        unassigned: Set<Point>,
        width: Int,
        height: Int,
        random: Random
    ): Pair<List<Point>, Direction>? {
        val forwardHeadDir = computeDirection(path[path.size - 2], path.last())
        val backwardCells = path.reversed()
        val backwardHeadDir = computeDirection(backwardCells[backwardCells.size - 2], backwardCells.last())

        val candidates = listOf(path to forwardHeadDir, backwardCells to backwardHeadDir)
        var best: Pair<List<Point>, Direction>? = null
        var bestScore = Int.MIN_VALUE

        for ((cells, headDir) in candidates) {
            val ownSet = cells.toSet()
            val head = cells.last()
            var curr = head + headDir
            var valid = true
            var unassignedHits = 0
            var raySteps = 0

            while (curr.x in 0 until width && curr.y in 0 until height) {
                if (curr in ownSet || curr in occupied) {
                    valid = false
                    break
                }
                if (curr in unassigned) {
                    unassignedHits++
                }
                raySteps++
                curr = curr + headDir
            }

            if (valid) {
                // Prefer arrows whose exit ray points across unassigned cells (so later arrows block them!)
                val score = unassignedHits * 10 + raySteps + random.nextInt(0, 3)
                if (score > bestScore) {
                    bestScore = score
                    best = cells to headDir
                }
            }
        }

        return best
    }

    private fun pickNonClashingColor(cells: List<Point>, placed: List<Arrow>, random: Random): Int {
        val cellSet = cells.toSet()
        val neighborColors = mutableSetOf<Int>()
        for (other in placed) {
            if (other.cells.any { pt -> Direction.entries.any { (pt + it) in cellSet } }) {
                neighborColors.add(other.colorIndex)
            }
        }
        val available = (0 until 5).filter { it !in neighborColors }
        return if (available.isNotEmpty()) {
            available[random.nextInt(available.size)]
        } else {
            random.nextInt(5)
        }
    }

    private fun buildGuaranteedFallbackBoard(
        mask: Set<Point>,
        width: Int,
        height: Int,
        levelNumber: Int
    ): List<Arrow> {
        // Deterministic outward-peeling fallback guaranteed 100% solvable
        val arrows = mutableListOf<Arrow>()
        var id = 1
        for (y in 1 until height - 1) {
            val row = (1 until width - 1).filter { Point(it, y) in mask }
            if (row.size >= 4) {
                val mid = row.size / 2
                val leftHalf = row.subList(0, mid).reversed().map { Point(it, y) }
                val rightHalf = row.subList(mid, row.size).map { Point(it, y) }
                if (leftHalf.size >= 2) {
                    arrows.add(Arrow(id++, id % 5, leftHalf, Direction.LEFT))
                }
                if (rightHalf.size >= 2) {
                    arrows.add(Arrow(id++, id % 5, rightHalf, Direction.RIGHT))
                }
            } else if (row.size >= 2) {
                arrows.add(Arrow(id++, id % 5, row.map { Point(it, y) }, Direction.RIGHT))
            }
        }
        if (arrows.isEmpty()) {
            arrows.add(Arrow(1, 0, listOf(Point(width / 2 - 1, height / 2), Point(width / 2, height / 2)), Direction.RIGHT))
        }
        return arrows
    }

    private fun computeDirection(prev: Point, head: Point): Direction {
        val dx = head.x - prev.x
        val dy = head.y - prev.y
        return when {
            dx > 0 -> Direction.RIGHT
            dx < 0 -> Direction.LEFT
            dy > 0 -> Direction.DOWN
            else -> Direction.UP
        }
    }

    private fun createConnectedMask(width: Int, height: Int, shape: String): Set<Point> {
        val raw = mutableSetOf<Point>()
        val cx = (width - 1) / 2.0
        val cy = (height - 1) / 2.0
        val rx = (width - 1) / 2.05
        val ry = (height - 1) / 2.05

        for (y in 0 until height) {
            for (x in 0 until width) {
                val dx = (x - cx) / rx
                val dy = (y - cy) / ry
                val inside = when (shape) {
                    "Heart" -> {
                        val hy = -dy + 0.15
                        val d = dx * dx + hy * hy - 0.85
                        d * d * d - dx * dx * hy * hy * hy <= 0.06
                    }
                    "Circle", "Balloon", "Apple" -> {
                        dx * dx + dy * dy <= 0.88
                    }
                    "Star" -> {
                        val angle = atan2(dy, dx)
                        val r = sqrt(dx * dx + dy * dy)
                        r <= 0.68 + 0.28 * cos(5 * angle - Math.PI / 2)
                    }
                    "Diamond" -> {
                        abs(dx) + abs(dy) <= 0.92
                    }
                    "House" -> {
                        (dy >= -0.15 && dy <= 0.85 && abs(dx) <= 0.72) ||
                            (dy < -0.15 && abs(dx) <= (dy + 0.95) * 0.95)
                    }
                    "Crown" -> {
                        (dy in 0.15..0.75 && abs(dx) <= 0.82) ||
                            (dy in -0.55..0.15 && (abs(dx) <= 0.20 || abs(abs(dx) - 0.68) <= 0.18))
                    }
                    "Rocket" -> {
                        (abs(dx) <= 0.36 && dy in -0.45..0.55) ||
                            (dy < -0.45 && abs(dx) <= (dy + 0.95) * 0.72) ||
                            (dy in 0.25..0.75 && abs(dx) <= 0.78)
                    }
                    "Tree" -> {
                        (abs(dx) <= 0.18 && dy in 0.40..0.85) ||
                            (dy in -0.85..0.40 && abs(dx) <= (dy + 0.95) * 0.65)
                    }
                    "Butterfly" -> {
                        val wing = (abs(dx) in 0.12..0.88) && (dy * dy * 1.4 + (abs(dx) - 0.45) * (abs(dx) - 0.45) <= 0.42)
                        val body = abs(dx) <= 0.14 && abs(dy) <= 0.68
                        wing || body
                    }
                    "Flower" -> {
                        val angle = atan2(dy, dx)
                        val r = sqrt(dx * dx + dy * dy)
                        r <= 0.64 + 0.26 * cos(6 * angle)
                    }
                    "Shield" -> {
                        (dy in -0.75..0.10 && abs(dx) <= 0.75) ||
                            (dy in 0.10..0.85 && abs(dx) <= (0.88 - dy) * 0.95)
                    }
                    "Moon" -> {
                        (dx * dx + dy * dy <= 0.86) && ((dx - 0.35) * (dx - 0.35) + dy * dy >= 0.46)
                    }
                    else -> {
                        (abs(dx) <= 0.78 && abs(dy) <= 0.78) && (dx * dx + dy * dy <= 1.05)
                    }
                }
                if (inside) {
                    raw.add(Point(x, y))
                }
            }
        }

        // Keep only the largest 4-connected component so there are never disconnected specks
        return largestConnectedComponent(raw).ifEmpty {
            val fallback = mutableSetOf<Point>()
            for (y in 1 until height - 1) {
                for (x in 1 until width - 1) {
                    fallback.add(Point(x, y))
                }
            }
            fallback
        }
    }

    private fun largestConnectedComponent(points: Set<Point>): Set<Point> {
        if (points.isEmpty()) return emptySet()
        val visited = HashSet<Point>(points.size)
        var best = emptySet<Point>()

        for (pt in points) {
            if (pt in visited) continue
            val comp = mutableSetOf<Point>()
            val queue = ArrayDeque<Point>()
            queue.add(pt)
            visited.add(pt)
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                comp.add(curr)
                for (dir in Direction.entries) {
                    val nxt = curr + dir
                    if (nxt in points && nxt !in visited) {
                        visited.add(nxt)
                        queue.add(nxt)
                    }
                }
            }
            if (comp.size > best.size) {
                best = comp
            }
        }
        return best
    }
}
