package com.example.sudoku.engine

import com.example.sudoku.model.Cell
import com.example.sudoku.model.SudokuBoard

object SudokuGenerator {

    // `clues` = how many numbers remain visible. More clues = easier.
    fun generate(clues: Int = 35): SudokuBoard {
        // Step 1: build a complete, valid solved board using the shuffled solver
        val solved = Array(9) { IntArray(9) }
        SudokuSolver.solve(solved, shuffled = true)

        // Step 2: randomly remove (81 - clues) cells to create the puzzle
        val toRemove = (0 until 81).shuffled().take(81 - clues)
        for (pos in toRemove) solved[pos / 9][pos % 9] = 0

        // Step 3: convert the raw int grid into our Cell model
        val cells = Array(9) { r ->
            Array(9) { c ->
                val v = solved[r][c]
                Cell(value = v, isGiven = v != 0)
            }
        }
        return SudokuBoard(cells)
    }
}
