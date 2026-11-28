package com.arrowkiller

import com.arrowkiller.game.Arrow
import com.arrowkiller.game.Direction
import com.arrowkiller.game.LevelGenerator
import com.arrowkiller.game.Point
import com.arrowkiller.game.PuzzleSolver
import com.arrowkiller.render.findNearestArrowAtPoint
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class LevelGeneratorTest {

    @Test
    fun levels1To100_areAllValidInterlockingAndGuaranteedSolvable() {
        for (lvl in 1..100) {
            val data = LevelGenerator.generateLevel(lvl)
            assertTrue("Level $lvl must have arrows", data.arrows.isNotEmpty())

            // Check no overlapping cells & valid connected paths
            val seenCells = mutableSetOf<Point>()
            for (arrow in data.arrows) {
                assertTrue("Arrow ${arrow.id} in level $lvl must have >= 2 cells", arrow.cells.size >= 2)
                for (i in arrow.cells.indices) {
                    val pt = arrow.cells[i]
                    assertTrue("Cell $pt outside grid in level $lvl", pt.x in 0 until data.width && pt.y in 0 until data.height)
                    assertTrue("Duplicate/overlapping cell $pt in level $lvl", seenCells.add(pt))
                    if (i > 0) {
                        val prev = arrow.cells[i - 1]
                        val manhattan = abs(pt.x - prev.x) + abs(pt.y - prev.y)
                        assertEquals("Non-adjacent cell step in arrow ${arrow.id} level $lvl", 1, manhattan)
                    }
                }
                val expectedHead = arrow.cells[arrow.cells.size - 2] + arrow.headDirection
                assertEquals("Head direction mismatch in arrow ${arrow.id} level $lvl", arrow.cells.last(), expectedHead)
            }

            val report = PuzzleSolver.solveGreedy(data.arrows, data.width, data.height)
            assertTrue("Level $lvl MUST be 100% solvable with zero deadlocks", report.solvable)
            assertEquals("Level $lvl must have 0 single-cell arrows", 0, report.singleCellCount)
            assertEquals("Level $lvl must have 0 self-blocking arrows", 0, report.selfBlockingCount)
            assertTrue(
                "Level $lvl should be interlocking (blockedRatio=${report.blockedRatio})",
                report.blockedRatio >= 0.50f
            )
            assertTrue(
                "Level $lvl dependencyDepth (${report.dependencyDepth}) too shallow",
                report.dependencyDepth >= 3
            )
        }
    }

    @Test
    fun smartHint_alwaysPicksFreeArrow() {
        for (lvl in listOf(1, 2, 4, 8, 25)) {
            val data = LevelGenerator.generateLevel(lvl)
            val hint = PuzzleSolver.pickBestHintArrow(data.arrows, data.width, data.height)
            assertNotNull("Level $lvl must have at least one free arrow for hint", hint)
            assertTrue(
                "Hint arrow must be FREE",
                PuzzleSolver.isArrowFree(hint!!, data.arrows, data.width, data.height)
            )
        }
    }

    @Test
    fun hitDetection_picksNearestArrowWithinToleranceAndIgnoresAir() {
        val a1 = Arrow(1, 0, listOf(Point(1, 1), Point(2, 1)), Direction.RIGHT)
        val a2 = Arrow(2, 1, listOf(Point(1, 4), Point(2, 4)), Direction.RIGHT)
        val arrows = listOf(a1, a2)

        val cellSize = 60f
        // Tap directly on segment of a1
        val hit1 = findNearestArrowAtPoint(
            tapX = 1.5f * cellSize,
            tapY = 1.5f * cellSize,
            activeArrows = arrows,
            startX = 0f,
            startY = 0f,
            cellSize = cellSize,
            minTolerancePx = 24f
        )
        assertEquals(a1.id, hit1?.id)

        // Tap far away in empty air
        val hitAir = findNearestArrowAtPoint(
            tapX = 10f * cellSize,
            tapY = 10f * cellSize,
            activeArrows = arrows,
            startX = 0f,
            startY = 0f,
            cellSize = cellSize,
            minTolerancePx = 24f
        )
        assertNull(hitAir)
    }
}
