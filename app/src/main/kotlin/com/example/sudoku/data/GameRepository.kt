package com.example.sudoku.data

import android.content.Context
import com.example.sudoku.model.Cell
import com.example.sudoku.model.Difficulty
import com.example.sudoku.model.SudokuBoard

class GameRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveGame(board: SudokuBoard, difficulty: Difficulty) {
        val given   = StringBuilder()
        val current = StringBuilder()

        for (r in 0..8) for (c in 0..8) {
            val cell = board.get(r, c)
            if (given.isNotEmpty()) { given.append(' '); current.append(' ') }
            given.append(if (cell.isGiven) cell.value else 0)
            current.append(cell.value)
        }

        prefs.edit()
            .putString(KEY_GIVEN, given.toString())
            .putString(KEY_CURRENT, current.toString())
            .putString(KEY_DIFFICULTY, difficulty.name)
            .apply()
    }

    // Returns null if there is no saved game.
    fun loadGame(): Pair<SudokuBoard, Difficulty>? {
        val givenStr   = prefs.getString(KEY_GIVEN, null)      ?: return null
        val currentStr = prefs.getString(KEY_CURRENT, null)    ?: return null
        val diffStr    = prefs.getString(KEY_DIFFICULTY, null) ?: return null

        val givens   = givenStr.split(' ').map { it.toInt() }
        val currents = currentStr.split(' ').map { it.toInt() }

        if (givens.size != 81 || currents.size != 81) return null

        val difficulty = runCatching { Difficulty.valueOf(diffStr) }.getOrDefault(Difficulty.MEDIUM)

        val cells = Array(9) { r ->
            Array(9) { c ->
                val idx     = r * 9 + c
                val isGiven = givens[idx] != 0
                Cell(value = currents[idx], isGiven = isGiven)
            }
        }
        return SudokuBoard(cells) to difficulty
    }

    fun clearGame() = prefs.edit().clear().apply()

    companion object {
        private const val PREFS_NAME    = "sudoku_save"
        private const val KEY_GIVEN      = "given"
        private const val KEY_CURRENT    = "current"
        private const val KEY_DIFFICULTY = "difficulty"
    }
}
