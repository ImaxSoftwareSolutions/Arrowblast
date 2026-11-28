package com.arrowkiller.game

enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun opposite(): Direction {
        return when (this) {
            UP -> DOWN
            DOWN -> UP
            LEFT -> RIGHT
            RIGHT -> LEFT
        }
    }
}

data class Point(val x: Int, val y: Int) {
    operator fun plus(dir: Direction) = Point(x + dir.dx, y + dir.dy)
}

data class Arrow(
    val id: Int,
    val colorIndex: Int,
    val cells: List<Point>, // cells[0] is tail, cells[last] is head
    val headDirection: Direction,
    val isRemoved: Boolean = false
) {
    val head: Point get() = cells.last()
    val tail: Point get() = cells.first()
}

enum class GameStatus {
    PLAYING, WON, LOST
}
