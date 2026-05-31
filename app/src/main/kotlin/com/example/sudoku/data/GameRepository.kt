package com.example.sudoku.data

import android.content.Context
import com.example.sudoku.model.Cell
import com.example.sudoku.model.Difficulty
import com.example.sudoku.model.SudokuBoard

class GameRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveGame(board: SudokuBoard, difficulty: Difficulty, elapsedSeconds: Int = 0) {
        val given   = StringBuilder()
        val current = StringBuilder()
        val notes   = StringBuilder()   // e.g. "137" per cell, "" if none

        for (r in 0..8) for (c in 0..8) {
            val cell = board.get(r, c)
            if (given.isNotEmpty()) { given.append(' '); current.append(' '); notes.append(' ') }
            given.append(if (cell.isGiven) cell.value else 0)
            current.append(cell.value)
            notes.append(cell.notes.sorted().joinToString("").ifEmpty { "_" })
        }

        prefs.edit()
            .putString(KEY_GIVEN, given.toString())
            .putString(KEY_CURRENT, current.toString())
            .putString(KEY_NOTES, notes.toString())
            .putString(KEY_DIFFICULTY, difficulty.name)
            .putInt(KEY_ELAPSED, elapsedSeconds)
            .apply()
    }

    fun loadGame(): Triple<SudokuBoard, Difficulty, Int>? {
        val givenStr   = prefs.getString(KEY_GIVEN, null)      ?: return null
        val currentStr = prefs.getString(KEY_CURRENT, null)    ?: return null
        val notesStr   = prefs.getString(KEY_NOTES, null)      ?: return null
        val diffStr    = prefs.getString(KEY_DIFFICULTY, null) ?: return null

        val givens   = givenStr.split(' ').map { it.toInt() }
        val currents = currentStr.split(' ').map { it.toInt() }
        val notesList = notesStr.split(' ')

        if (givens.size != 81 || currents.size != 81 || notesList.size != 81) return null

        val difficulty     = runCatching { Difficulty.valueOf(diffStr) }.getOrDefault(Difficulty.MEDIUM)
        val elapsedSeconds = prefs.getInt(KEY_ELAPSED, 0)

        val cells = Array(9) { r ->
            Array(9) { c ->
                val idx       = r * 9 + c
                val isGiven   = givens[idx] != 0
                val cellNotes = if (notesList[idx] == "_") emptySet()
                                else notesList[idx].map { ch -> ch.digitToInt() }.toSet()
                Cell(value = currents[idx], isGiven = isGiven, notes = cellNotes)
            }
        }
        return Triple(SudokuBoard(cells), difficulty, elapsedSeconds)
    }

    fun clearGame() = prefs.edit().clear().apply()

    companion object {
        private const val PREFS_NAME     = "sudoku_save"
        private const val KEY_GIVEN      = "given"
        private const val KEY_CURRENT    = "current"
        private const val KEY_NOTES      = "notes"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_ELAPSED    = "elapsed"
    }
}
