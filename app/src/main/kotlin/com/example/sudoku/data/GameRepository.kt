package com.example.sudoku.data

import android.content.Context
import com.example.sudoku.model.Cell
import com.example.sudoku.model.Difficulty
import com.example.sudoku.model.SudokuBoard

class GameRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ── Game state ────────────────────────────────────────────────────────────

    fun saveGame(board: SudokuBoard, difficulty: Difficulty, elapsedSeconds: Int = 0, isDaily: Boolean = false) {
        val given = StringBuilder(); val current = StringBuilder(); val notes = StringBuilder()

        for (r in 0..8) for (c in 0..8) {
            val cell = board.get(r, c)
            if (given.isNotEmpty()) { given.append(' '); current.append(' '); notes.append(' ') }
            given.append(if (cell.isGiven) cell.value else 0)
            current.append(cell.value)
            notes.append(cell.notes.sorted().joinToString("").ifEmpty { "_" })
        }

        prefs.edit()
            .putString(KEY_GIVEN,      given.toString())
            .putString(KEY_CURRENT,    current.toString())
            .putString(KEY_NOTES,      notes.toString())
            .putString(KEY_DIFFICULTY, difficulty.name)
            .putInt   (KEY_ELAPSED,    elapsedSeconds)
            .putBoolean(KEY_IS_DAILY,  isDaily)
            .apply()
    }

    fun loadGame(): Triple<SudokuBoard, Difficulty, Int>? {
        val givenStr   = prefs.getString(KEY_GIVEN,      null) ?: return null
        val currentStr = prefs.getString(KEY_CURRENT,    null) ?: return null
        val notesStr   = prefs.getString(KEY_NOTES,      null) ?: return null
        val diffStr    = prefs.getString(KEY_DIFFICULTY, null) ?: return null

        val givens    = givenStr.split(' ').map { it.toInt() }
        val currents  = currentStr.split(' ').map { it.toInt() }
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

    fun loadIsDaily(): Boolean = prefs.getBoolean(KEY_IS_DAILY, false)

    fun clearGame() = prefs.edit()
        .remove(KEY_GIVEN).remove(KEY_CURRENT).remove(KEY_NOTES)
        .remove(KEY_DIFFICULTY).remove(KEY_ELAPSED).remove(KEY_IS_DAILY)
        .apply()

    // ── Best times ────────────────────────────────────────────────────────────

    // Returns the stored best time in seconds, or null if none recorded yet.
    fun getBestTime(difficulty: Difficulty): Int? {
        val v = prefs.getInt(bestTimeKey(difficulty), -1)
        return if (v == -1) null else v
    }

    // Saves the time if it beats the current record. Returns true if it's a new best.
    fun updateBestTime(difficulty: Difficulty, seconds: Int): Boolean {
        val current = getBestTime(difficulty)
        return if (current == null || seconds < current) {
            prefs.edit().putInt(bestTimeKey(difficulty), seconds).apply()
            true
        } else false
    }

    fun clearBestTimes() {
        val edit = prefs.edit()
        Difficulty.entries.forEach { edit.remove(bestTimeKey(it)) }
        edit.apply()
    }

    // ── Dark mode ─────────────────────────────────────────────────────────────

    fun saveDarkMode(isDark: Boolean) = prefs.edit().putBoolean(KEY_DARK_MODE, isDark).apply()
    fun loadDarkMode(): Boolean = prefs.getBoolean(KEY_DARK_MODE, false)

    // ── Daily puzzle ──────────────────────────────────────────────────────────

    fun isDailyCompleted(dateEpochDay: Long): Boolean =
        prefs.getLong(KEY_DAILY_COMPLETED, -1L) == dateEpochDay

    fun markDailyCompleted(dateEpochDay: Long) =
        prefs.edit().putLong(KEY_DAILY_COMPLETED, dateEpochDay).apply()

    // ── Keys ──────────────────────────────────────────────────────────────────

    private fun bestTimeKey(d: Difficulty) = "best_${d.name}"

    companion object {
        private const val PREFS_NAME        = "sudoku_save"
        private const val KEY_GIVEN         = "given"
        private const val KEY_CURRENT       = "current"
        private const val KEY_NOTES         = "notes"
        private const val KEY_DIFFICULTY    = "difficulty"
        private const val KEY_ELAPSED       = "elapsed"
        private const val KEY_IS_DAILY      = "is_daily"
        private const val KEY_DARK_MODE     = "dark_mode"
        private const val KEY_DAILY_COMPLETED = "daily_completed"
    }
}
