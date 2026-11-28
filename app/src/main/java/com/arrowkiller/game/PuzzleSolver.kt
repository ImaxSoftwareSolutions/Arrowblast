package com.arrowkiller.game

data class BlockerInfo(
    val blockingArrow: Arrow,
    val hitCell: Point
)

data class SolveReport(
    val solvable: Boolean,
    val totalArrows: Int,
    val freeAtStart: Int,
    val blockedRatio: Float,
    val dependencyDepth: Int,
    val averageFreeCount: Float,
    val singleCellCount: Int,
    val selfBlockingCount: Int
)

object PuzzleSolver {

    fun computeExitRay(arrow: Arrow, width: Int, height: Int): List<Point> {
        val ray = mutableListOf<Point>()
        var curr = arrow.head + arrow.headDirection
        while (curr.x in 0 until width && curr.y in 0 until height) {
            ray.add(curr)
            curr = curr + arrow.headDirection
        }
        return ray
    }

    fun hasSelfCollision(arrow: Arrow, width: Int, height: Int): Boolean {
        val ownCells = arrow.cells.toSet()
        var curr = arrow.head + arrow.headDirection
        while (curr.x in 0 until width && curr.y in 0 until height) {
            if (curr in ownCells) return true
            curr = curr + arrow.headDirection
        }
        return false
    }

    fun findFirstBlocker(
        arrow: Arrow,
        activeArrows: List<Arrow>,
        width: Int,
        height: Int
    ): BlockerInfo? {
        val cellOwner = HashMap<Point, Arrow>(activeArrows.size * 4)
        for (other in activeArrows) {
            if (other.isRemoved || other.id == arrow.id) continue
            for (pt in other.cells) {
                cellOwner[pt] = other
            }
        }
        val ownCells = arrow.cells.toSet()
        var curr = arrow.head + arrow.headDirection
        while (curr.x in 0 until width && curr.y in 0 until height) {
            if (curr in ownCells) {
                return BlockerInfo(arrow, curr)
            }
            val owner = cellOwner[curr]
            if (owner != null) {
                return BlockerInfo(owner, curr)
            }
            curr = curr + arrow.headDirection
        }
        return null
    }

    fun isArrowFree(
        arrow: Arrow,
        activeArrows: List<Arrow>,
        width: Int,
        height: Int
    ): Boolean = findFirstBlocker(arrow, activeArrows, width, height) == null

    fun solveGreedy(arrows: List<Arrow>, width: Int, height: Int): SolveReport {
        if (arrows.isEmpty()) {
            return SolveReport(
                solvable = false,
                totalArrows = 0,
                freeAtStart = 0,
                blockedRatio = 0f,
                dependencyDepth = 0,
                averageFreeCount = 0f,
                singleCellCount = 0,
                selfBlockingCount = 0
            )
        }

        val singleCellCount = arrows.count { it.cells.size < 2 }
        val selfBlockingCount = arrows.count { hasSelfCollision(it, width, height) }

        val remaining = arrows.map { it.copy(isRemoved = false) }.toMutableList()
        var depth = 0
        var freeAtStart = 0
        var totalFreeSum = 0
        var steps = 0

        while (remaining.isNotEmpty()) {
            val freeWave = remaining.filter { isArrowFree(it, remaining, width, height) }
            if (freeWave.isEmpty()) {
                return SolveReport(
                    solvable = false,
                    totalArrows = arrows.size,
                    freeAtStart = freeAtStart,
                    blockedRatio = if (arrows.isNotEmpty()) (arrows.size - freeAtStart).toFloat() / arrows.size else 0f,
                    dependencyDepth = depth,
                    averageFreeCount = if (steps > 0) totalFreeSum.toFloat() / steps else 0f,
                    singleCellCount = singleCellCount,
                    selfBlockingCount = selfBlockingCount
                )
            }
            if (depth == 0) {
                freeAtStart = freeWave.size
            }
            totalFreeSum += freeWave.size
            steps++
            depth++
            val waveIds = freeWave.map { it.id }.toSet()
            remaining.removeAll { it.id in waveIds }
        }

        val blockedRatio = (arrows.size - freeAtStart).toFloat() / arrows.size
        return SolveReport(
            solvable = true,
            totalArrows = arrows.size,
            freeAtStart = freeAtStart,
            blockedRatio = blockedRatio,
            dependencyDepth = depth,
            averageFreeCount = if (steps > 0) totalFreeSum.toFloat() / steps else 0f,
            singleCellCount = singleCellCount,
            selfBlockingCount = selfBlockingCount
        )
    }

    /**
     * Picks the best free arrow for a hint: prefers the one that unlocks the most currently blocked arrows.
     */
    fun pickBestHintArrow(activeArrows: List<Arrow>, width: Int, height: Int): Arrow? {
        val remaining = activeArrows.filter { !it.isRemoved }
        val freeNow = remaining.filter { isArrowFree(it, remaining, width, height) }
        if (freeNow.isEmpty()) return null
        if (freeNow.size == 1) return freeNow.first()

        val currentFreeIds = freeNow.map { it.id }.toSet()
        return freeNow.maxByOrNull { candidate ->
            val afterRemoval = remaining.filter { it.id != candidate.id }
            val newlyFreed = afterRemoval.count {
                it.id !in currentFreeIds && isArrowFree(it, afterRemoval, width, height)
            }
            newlyFreed * 100 + candidate.cells.size
        }
    }
}
