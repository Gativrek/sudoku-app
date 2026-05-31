package com.example.sudoku.engine

import com.example.sudoku.model.Cell
import com.example.sudoku.model.SudokuBoard
import kotlin.random.Random

object SudokuGenerator {

    // `seed` is used for daily puzzles — same seed → same puzzle every time.
    // Pass null for a random game.
    fun generate(clues: Int = 35, seed: Long? = null): SudokuBoard {
        val random = if (seed != null) Random(seed) else Random.Default

        val solved = Array(9) { IntArray(9) }
        SudokuSolver.solve(solved, random, shuffled = true)

        val toRemove = (0 until 81).shuffled(random).take(81 - clues)
        for (pos in toRemove) solved[pos / 9][pos % 9] = 0

        val cells = Array(9) { r ->
            Array(9) { c ->
                val v = solved[r][c]
                Cell(value = v, isGiven = v != 0)
            }
        }
        return SudokuBoard(cells)
    }
}
