package com.example.sudoku.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sudoku.data.GameRepository
import com.example.sudoku.engine.SudokuGenerator
import com.example.sudoku.engine.SudokuSolver
import com.example.sudoku.model.Cell
import com.example.sudoku.model.Difficulty
import com.example.sudoku.model.SudokuBoard
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class GameState(
    val board: SudokuBoard = SudokuBoard(),
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val selectedCell: Pair<Int, Int>? = null,
    val isComplete: Boolean = false,
    val isNoteMode: Boolean = false,
    val canUndo: Boolean = false,
    val elapsedSeconds: Int = 0,
    val isPaused: Boolean = false,
    val completedDigits: Set<Int> = emptySet(),  // digits where all 9 are placed
    val hintCell: Pair<Int, Int>? = null,         // highlighted by hint system
    val showErrors: Boolean = true,               // false by default on Hard
    val isDarkMode: Boolean = false,
    val isDaily: Boolean = false,
    val isNewBestTime: Boolean = false,           // shown in win dialog
    val bestTimes: Map<Difficulty, Int> = emptyMap()
)

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = GameRepository(app)
    private val _state     = MutableStateFlow(GameState())
    val state              = _state.asStateFlow()

    private val history  = ArrayDeque<SudokuBoard>()
    private var timerJob: Job? = null

    init {
        val isDark    = repository.loadDarkMode()
        val bestTimes = Difficulty.entries.mapNotNull { d ->
            repository.getBestTime(d)?.let { d to it }
        }.toMap()

        val saved = repository.loadGame()
        if (saved != null) {
            val (board, difficulty, elapsed) = saved
            val isDaily   = repository.loadIsDaily()
            val validated = markErrors(board)
            _state.value  = GameState(
                board          = validated,
                difficulty     = difficulty,
                elapsedSeconds = elapsed,
                isComplete     = checkComplete(validated),
                completedDigits = computeCompletedDigits(validated),
                showErrors     = difficulty != Difficulty.HARD,
                isDarkMode     = isDark,
                isDaily        = isDaily,
                bestTimes      = bestTimes
            )
            if (!checkComplete(validated)) startTimer()
        } else {
            _state.value = GameState(isDarkMode = isDark, bestTimes = bestTimes)
            newGame(Difficulty.MEDIUM)
        }
    }

    // ── New game ──────────────────────────────────────────────────────────────

    fun newGame(difficulty: Difficulty) {
        stopTimer(); history.clear(); repository.clearGame()
        val board = SudokuGenerator.generate(difficulty.clues)
        _state.update {
            it.copy(
                board           = board,
                difficulty      = difficulty,
                selectedCell    = null,
                isComplete      = false,
                isNoteMode      = false,
                canUndo         = false,
                elapsedSeconds  = 0,
                isPaused        = false,
                completedDigits = emptySet(),
                hintCell        = null,
                showErrors      = difficulty != Difficulty.HARD,
                isDaily         = false,
                isNewBestTime   = false
            )
        }
        repository.saveGame(board, difficulty, 0, isDaily = false)
        startTimer()
    }

    fun newDailyGame() {
        val today     = LocalDate.now()
        val epochDay  = today.toEpochDay()
        val difficulty = Difficulty.MEDIUM

        stopTimer(); history.clear(); repository.clearGame()
        // Same seed = same puzzle for everyone on the same day
        val board = SudokuGenerator.generate(difficulty.clues, seed = epochDay)
        _state.update {
            it.copy(
                board           = board,
                difficulty      = difficulty,
                selectedCell    = null,
                isComplete      = repository.isDailyCompleted(epochDay),
                isNoteMode      = false,
                canUndo         = false,
                elapsedSeconds  = 0,
                isPaused        = false,
                completedDigits = emptySet(),
                hintCell        = null,
                showErrors      = true,
                isDaily         = true,
                isNewBestTime   = false
            )
        }
        repository.saveGame(board, difficulty, 0, isDaily = true)
        if (!repository.isDailyCompleted(epochDay)) startTimer()
    }

    // ── Cell interaction ──────────────────────────────────────────────────────

    fun selectCell(row: Int, col: Int) {
        _state.update { it.copy(selectedCell = row to col, hintCell = null) }
    }

    fun enterNumber(num: Int) {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return

        pushHistory()

        val newBoard = if (_state.value.isNoteMode) {
            if (cell.value != 0) return
            val updated = if (num in cell.notes) cell.notes - num else cell.notes + num
            _state.value.board.set(row, col, cell.copy(notes = updated))
        } else {
            // Pen mode: place digit, wipe this cell's notes, then auto-clear peer notes
            val placed = _state.value.board.set(row, col, cell.copy(value = num, notes = emptySet()))
            clearPeerNotes(placed, row, col, num)
        }

        val validated = markErrors(newBoard)
        val complete  = checkComplete(validated)

        if (complete) {
            stopTimer()
            val elapsed   = _state.value.elapsedSeconds
            val diff      = _state.value.difficulty
            val isNewBest = repository.updateBestTime(diff, elapsed)
            val bestTimes = Difficulty.entries.mapNotNull { d ->
                repository.getBestTime(d)?.let { d to it }
            }.toMap()
            if (_state.value.isDaily) repository.markDailyCompleted(LocalDate.now().toEpochDay())
            _state.update {
                it.copy(
                    board           = validated,
                    isComplete      = true,
                    completedDigits = computeCompletedDigits(validated),
                    canUndo         = true,
                    hintCell        = null,
                    isNewBestTime   = isNewBest,
                    bestTimes       = bestTimes
                )
            }
        } else {
            _state.update {
                it.copy(
                    board           = validated,
                    completedDigits = computeCompletedDigits(validated),
                    canUndo         = true,
                    hintCell        = null
                )
            }
        }
        repository.saveGame(validated, _state.value.difficulty, _state.value.elapsedSeconds, _state.value.isDaily)
    }

    fun clearCell() {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return
        if (cell.value == 0 && cell.notes.isEmpty()) return

        pushHistory()
        val newBoard = _state.value.board.set(row, col, Cell())
        _state.update {
            it.copy(board = newBoard, isComplete = false, canUndo = true, hintCell = null,
                    completedDigits = computeCompletedDigits(newBoard))
        }
        repository.saveGame(newBoard, _state.value.difficulty, _state.value.elapsedSeconds, _state.value.isDaily)
    }

    fun undo() {
        val previous  = history.removeLastOrNull() ?: return
        val validated = markErrors(previous)
        _state.update {
            it.copy(
                board           = validated,
                isComplete      = checkComplete(validated),
                canUndo         = history.isNotEmpty(),
                completedDigits = computeCompletedDigits(validated),
                hintCell        = null
            )
        }
        repository.saveGame(validated, _state.value.difficulty, _state.value.elapsedSeconds, _state.value.isDaily)
    }

    // ── Modes & toggles ───────────────────────────────────────────────────────

    fun toggleNoteMode()  { _state.update { it.copy(isNoteMode = !it.isNoteMode) } }
    fun toggleShowErrors(){ _state.update { it.copy(showErrors = !it.showErrors) } }
    fun toggleDarkMode()  {
        val isDark = !_state.value.isDarkMode
        repository.saveDarkMode(isDark)
        _state.update { it.copy(isDarkMode = isDark) }
    }

    fun togglePause() {
        val pausing = !_state.value.isPaused
        if (pausing) stopTimer() else startTimer()
        _state.update { it.copy(isPaused = pausing) }
    }

    // ── Auto-fill candidates (Easy only) ──────────────────────────────────────

    fun autoFillCandidates() {
        if (_state.value.difficulty != Difficulty.EASY) return
        var board = _state.value.board
        val raw = Array(9) { r -> IntArray(9) { c -> board.get(r, c).value } }

        for (r in 0..8) for (c in 0..8) {
            val cell = board.get(r, c)
            if (cell.value == 0) {
                val candidates = SudokuSolver.candidates(raw, r, c).toSet()
                board = board.set(r, c, cell.copy(notes = candidates))
            }
        }
        pushHistory()
        _state.update { it.copy(board = board, canUndo = true) }
        repository.saveGame(board, _state.value.difficulty, _state.value.elapsedSeconds, _state.value.isDaily)
    }

    // ── Hint ──────────────────────────────────────────────────────────────────

    fun requestHint() {
        if (_state.value.isComplete || _state.value.isPaused) return
        val board = _state.value.board
        val raw   = Array(9) { r -> IntArray(9) { c -> board.get(r, c).value } }

        // Prefer a naked single (only one valid candidate) — easiest to understand
        var bestCell: Pair<Int, Int>? = null
        var bestCount = Int.MAX_VALUE

        for (r in 0..8) for (c in 0..8) {
            if (board.get(r, c).value == 0) {
                val count = SudokuSolver.candidates(raw, r, c).size
                if (count < bestCount) { bestCount = count; bestCell = r to c }
            }
        }

        bestCell?.let { (r, c) ->
            _state.update { it.copy(selectedCell = r to c, hintCell = r to c) }
        }
    }

    // ── Timer ─────────────────────────────────────────────────────────────────

    fun pauseTimer()  = stopTimer()
    fun resumeTimer() { if (!_state.value.isComplete && !_state.value.isPaused) startTimer() }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _state.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
            }
        }
    }

    private fun stopTimer() { timerJob?.cancel(); timerJob = null }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun pushHistory() {
        history.addLast(_state.value.board)
        if (history.size > 50) history.removeFirst()
    }

    // When a digit is placed, remove it from pencil notes in the same row, col, and box.
    private fun clearPeerNotes(board: SudokuBoard, row: Int, col: Int, num: Int): SudokuBoard {
        var b = board
        val peers = mutableListOf<Pair<Int,Int>>()
        for (i in 0..8) { peers.add(row to i); peers.add(i to col) }
        val br = (row / 3) * 3; val bc = (col / 3) * 3
        for (r in br until br + 3) for (c in bc until bc + 3) peers.add(r to c)

        for ((r, c) in peers) {
            val cell = b.get(r, c)
            if (num in cell.notes) b = b.set(r, c, cell.copy(notes = cell.notes - num))
        }
        return b
    }

    private fun markErrors(board: SudokuBoard): SudokuBoard {
        var b = board
        for (r in 0..8) for (c in 0..8) {
            val cell = b.get(r, c)
            if (cell.value != 0 && !cell.isGiven) {
                val raw = Array(9) { row -> IntArray(9) { col -> b.get(row, col).value } }
                raw[r][c] = 0
                b = b.set(r, c, cell.copy(isError = !SudokuSolver.isValid(raw, r, c, cell.value)))
            }
        }
        return b
    }

    private fun checkComplete(board: SudokuBoard): Boolean {
        for (r in 0..8) for (c in 0..8) {
            val cell = board.get(r, c)
            if (cell.value == 0 || cell.isError) return false
        }
        return true
    }

    private fun computeCompletedDigits(board: SudokuBoard): Set<Int> {
        val counts = IntArray(10)
        for (r in 0..8) for (c in 0..8) counts[board.get(r, c).value]++
        return (1..9).filter { counts[it] == 9 }.toSet()
    }
}
