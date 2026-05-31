package com.example.sudoku.engine

// Backtracking solver. Works on a raw Int[9][9] grid (0 = empty).
// We use this both to generate full boards and to validate moves.
object SudokuSolver {

    // Fills the board in-place. Returns true if a solution was found.
    // Pass a shuffled list so generated boards aren't always the same.
    fun solve(board: Array<IntArray>, shuffled: Boolean = false): Boolean {
        val empty = findEmpty(board) ?: return true  // no empty cell = solved

        val (row, col) = empty
        val candidates = if (shuffled) (1..9).shuffled() else 1..9

        for (num in candidates) {
            if (isValid(board, row, col, num)) {
                board[row][col] = num
                if (solve(board, shuffled)) return true
                board[row][col] = 0  // backtrack
            }
        }
        return false  // no valid number found — trigger backtrack above
    }

    // Check if placing `num` at (row, col) breaks any Sudoku rule.
    fun isValid(board: Array<IntArray>, row: Int, col: Int, num: Int): Boolean {
        // Row must not already contain num
        if (board[row].contains(num)) return false
        // Column must not already contain num
        if (board.any { it[col] == num }) return false
        // The 3x3 box must not already contain num
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in boxRow until boxRow + 3)
            for (c in boxCol until boxCol + 3)
                if (board[r][c] == num) return false
        return true
    }

    private fun findEmpty(board: Array<IntArray>): Pair<Int, Int>? {
        for (r in 0..8)
            for (c in 0..8)
                if (board[r][c] == 0) return r to c
        return null
    }
}
