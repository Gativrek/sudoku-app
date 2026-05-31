package com.example.sudoku.model

// A single cell on the board.
// isGiven = true means it was part of the original puzzle and can't be changed.
// notes holds candidate digits the user has pencilled in (only shown when value == 0).
data class Cell(
    val value: Int = 0,          // 0 means empty
    val isGiven: Boolean = false,
    val isError: Boolean = false,
    val notes: Set<Int> = emptySet()
)

// The full 9x9 board, stored as an immutable 2D array of Cells.
// We use a data class so Compose can detect changes via equality checks.
data class SudokuBoard(
    val cells: Array<Array<Cell>> = Array(9) { Array(9) { Cell() } }
) {
    fun get(row: Int, col: Int): Cell = cells[row][col]

    // Returns a new board with one cell replaced — we never mutate in place.
    fun set(row: Int, col: Int, cell: Cell): SudokuBoard {
        val newCells = cells.map { it.copyOf() }.toTypedArray()
        newCells[row][col] = cell
        return copy(cells = newCells)
    }

    // Array equality requires a manual override in Kotlin data classes.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SudokuBoard) return false
        return cells.contentDeepEquals(other.cells)
    }

    override fun hashCode(): Int = cells.contentDeepHashCode()
}
