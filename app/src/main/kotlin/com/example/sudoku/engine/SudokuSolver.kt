package com.example.sudoku.engine

import kotlin.random.Random

object SudokuSolver {

    // `random` is passed in so the generator can use a seeded RNG for daily puzzles.
    fun solve(board: Array<IntArray>, random: Random = Random.Default, shuffled: Boolean = false): Boolean {
        val empty = findEmpty(board) ?: return true

        val (row, col) = empty
        val candidates = if (shuffled) (1..9).shuffled(random) else 1..9

        for (num in candidates) {
            if (isValid(board, row, col, num)) {
                board[row][col] = num
                if (solve(board, random, shuffled)) return true
                board[row][col] = 0
            }
        }
        return false
    }

    fun isValid(board: Array<IntArray>, row: Int, col: Int, num: Int): Boolean {
        if (board[row].contains(num)) return false
        if (board.any { it[col] == num }) return false
        val boxRow = (row / 3) * 3
        val boxCol = (col / 3) * 3
        for (r in boxRow until boxRow + 3)
            for (c in boxCol until boxCol + 3)
                if (board[r][c] == num) return false
        return true
    }

    // Returns all valid candidates for a given empty cell.
    fun candidates(board: Array<IntArray>, row: Int, col: Int): List<Int> =
        (1..9).filter { isValid(board, row, col, it) }

    private fun findEmpty(board: Array<IntArray>): Pair<Int, Int>? {
        for (r in 0..8) for (c in 0..8) if (board[r][c] == 0) return r to c
        return null
    }
}
