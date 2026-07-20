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
    val showWinDialog: Boolean = false,   // separate from isComplete so it can be dismissed
    val isNoteMode: Boolean = false,
    val canUndo: Boolean = false,
    val elapsedSeconds: Int = 0,
    val isPaused: Boolean = false,
    val completedDigits: Set<Int> = emptySet(),
    val hintCell: Pair<Int, Int>? = null,
    val showErrors: Boolean = true,
    val isDarkMode: Boolean = false,
    val isDaily: Boolean = false,
    val isNewBestTime: Boolean = false,
    val bestTimes: Map<Difficulty, Int> = emptyMap(),
    val dailyCompletedToday: Boolean = false
)

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = GameRepository(app)
    private val _state     = MutableStateFlow(GameState())
    val state              = _state.asStateFlow()

    private val history  = ArrayDeque<SudokuBoard>()
    private var timerJob: Job? = null

    init {
        val isDark    = repository.loadDarkMode()
        val bestTimes = loadBestTimes()
        val dailyDone = repository.isDailyCompleted(LocalDate.now().toEpochDay())

        val saved = repository.loadGame()
        if (saved != null) {
            val (board, difficulty, elapsed) = saved
            val validated = markErrors(board)
            _state.value = GameState(
                board               = validated,
                difficulty          = difficulty,
                elapsedSeconds      = elapsed,
                isComplete          = checkComplete(validated),
                completedDigits     = computeCompletedDigits(validated),
                showErrors          = difficulty != Difficulty.HARD,
                isDarkMode          = isDark,
                isDaily             = repository.loadIsDaily(),
                bestTimes           = bestTimes,
                dailyCompletedToday = dailyDone
            )
            if (!checkComplete(validated)) startTimer()
        } else {
            _state.value = GameState(
                isDarkMode = isDark, bestTimes = bestTimes, dailyCompletedToday = dailyDone
            )
            newGame(Difficulty.MEDIUM)
        }
    }

    // ── New game ──────────────────────────────────────────────────────────────

    fun newGame(difficulty: Difficulty) {
        startFresh(SudokuGenerator.generate(difficulty.clues), difficulty, isDaily = false)
    }

    fun newDailyGame() {
        val epochDay = LocalDate.now().toEpochDay()
        val board    = SudokuGenerator.generate(Difficulty.MEDIUM.clues, seed = epochDay)
        startFresh(board, Difficulty.MEDIUM, isDaily = true)
    }

    private fun startFresh(board: SudokuBoard, difficulty: Difficulty, isDaily: Boolean) {
        stopTimer(); history.clear(); repository.clearGame()
        _state.update {
            it.copy(
                board           = board,
                difficulty      = difficulty,
                selectedCell    = null,
                isComplete      = false,
                showWinDialog   = false,
                isNoteMode      = false,
                canUndo         = false,
                elapsedSeconds  = 0,
                isPaused        = false,
                completedDigits = emptySet(),
                hintCell        = null,
                showErrors      = if (isDaily) true else difficulty != Difficulty.HARD,
                isDaily         = isDaily,
                isNewBestTime   = false
            )
        }
        repository.saveGame(board, difficulty, 0, isDaily)
        startTimer()
    }

    // ── Cell interaction ──────────────────────────────────────────────────────

    fun selectCell(row: Int, col: Int) {
        _state.update { it.copy(selectedCell = row to col, hintCell = null) }
    }

    fun enterNumber(num: Int) {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return

        // Compute the new board BEFORE touching history, so early returns
        // (e.g. noting on a filled cell) don't push a bogus undo entry.
        val newBoard = if (_state.value.isNoteMode) {
            if (cell.value != 0) return
            val updated = if (num in cell.notes) cell.notes - num else cell.notes + num
            _state.value.board.set(row, col, cell.copy(notes = updated))
        } else {
            val placed = _state.value.board.set(row, col, cell.copy(value = num, notes = emptySet()))
            clearPeerNotes(placed, row, col, num)
        }

        pushHistory()
        commitBoard(newBoard)
    }

    fun clearCell() {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return
        if (cell.value == 0 && cell.notes.isEmpty()) return

        pushHistory()
        commitBoard(_state.value.board.set(row, col, Cell()))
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

    // ── Hint ──────────────────────────────────────────────────────────────────

    // Solves the board and fills in the correct digit for one cell:
    // the selected cell if it's empty, otherwise the easiest cell to
    // deduce (fewest candidates). The filled cell is highlighted amber.
    fun requestHint() {
        val s = _state.value
        if (s.isComplete || s.isPaused) return

        val solution = solveFromCurrent(s.board) ?: return
        val target = s.selectedCell?.takeIf { (r, c) -> s.board.get(r, c).value == 0 }
            ?: easiestEmptyCell(s.board)
            ?: return

        val (row, col) = target
        val correct = solution[row][col]

        pushHistory()
        val placed = s.board.set(row, col, s.board.get(row, col).copy(value = correct, notes = emptySet()))
        commitBoard(clearPeerNotes(placed, row, col, correct), hintCell = target, selected = target)
    }

    // Solve using givens + the user's non-conflicting entries. If those entries
    // make the board unsolvable, fall back to solving from the givens alone.
    private fun solveFromCurrent(board: SudokuBoard): Array<IntArray>? {
        val fromCurrent = Array(9) { r ->
            IntArray(9) { c ->
                val cell = board.get(r, c)
                if (cell.isError) 0 else cell.value
            }
        }
        if (SudokuSolver.solve(fromCurrent)) return fromCurrent

        val fromGivens = Array(9) { r ->
            IntArray(9) { c ->
                val cell = board.get(r, c)
                if (cell.isGiven) cell.value else 0
            }
        }
        return if (SudokuSolver.solve(fromGivens)) fromGivens else null
    }

    private fun easiestEmptyCell(board: SudokuBoard): Pair<Int, Int>? {
        val raw = Array(9) { r -> IntArray(9) { c -> board.get(r, c).value } }
        var best: Pair<Int, Int>? = null
        var bestCount = Int.MAX_VALUE
        for (r in 0..8) for (c in 0..8) {
            if (board.get(r, c).value == 0) {
                val count = SudokuSolver.candidates(raw, r, c).size
                if (count in 1 until bestCount) { bestCount = count; best = r to c }
            }
        }
        return best
    }

    // ── Shared commit path: validate, detect completion, persist ─────────────

    private fun commitBoard(
        newBoard: SudokuBoard,
        hintCell: Pair<Int, Int>? = null,
        selected: Pair<Int, Int>? = _state.value.selectedCell
    ) {
        val validated = markErrors(newBoard)
        val complete  = checkComplete(validated)

        if (complete) {
            stopTimer()
            val elapsed   = _state.value.elapsedSeconds
            val diff      = _state.value.difficulty
            val isNewBest = repository.updateBestTime(diff, elapsed)
            if (_state.value.isDaily) repository.markDailyCompleted(LocalDate.now().toEpochDay())
            _state.update {
                it.copy(
                    board               = validated,
                    selectedCell        = selected,
                    isComplete          = true,
                    showWinDialog       = true,
                    completedDigits     = computeCompletedDigits(validated),
                    canUndo             = true,
                    hintCell            = null,
                    isNewBestTime       = isNewBest,
                    bestTimes           = loadBestTimes(),
                    dailyCompletedToday = it.dailyCompletedToday || it.isDaily
                )
            }
        } else {
            _state.update {
                it.copy(
                    board           = validated,
                    selectedCell    = selected,
                    isComplete      = false,
                    completedDigits = computeCompletedDigits(validated),
                    canUndo         = true,
                    hintCell        = hintCell
                )
            }
        }
        repository.saveGame(validated, _state.value.difficulty, _state.value.elapsedSeconds, _state.value.isDaily)
    }

    fun dismissWinDialog() {
        _state.update { it.copy(showWinDialog = false) }
    }

    fun resetBestTimes() {
        repository.clearBestTimes()
        _state.update { it.copy(bestTimes = emptyMap(), isNewBestTime = false) }
    }

    // ── Modes & toggles ───────────────────────────────────────────────────────

    fun toggleNoteMode()   { _state.update { it.copy(isNoteMode = !it.isNoteMode) } }
    fun toggleShowErrors() { _state.update { it.copy(showErrors = !it.showErrors) } }
    fun toggleDarkMode() {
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
                board = board.set(r, c, cell.copy(notes = SudokuSolver.candidates(raw, r, c).toSet()))
            }
        }
        pushHistory()
        _state.update { it.copy(board = board, canUndo = true) }
        repository.saveGame(board, _state.value.difficulty, _state.value.elapsedSeconds, _state.value.isDaily)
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

    private fun loadBestTimes(): Map<Difficulty, Int> =
        Difficulty.entries.mapNotNull { d -> repository.getBestTime(d)?.let { d to it } }.toMap()

    private fun pushHistory() {
        history.addLast(_state.value.board)
        if (history.size > 50) history.removeFirst()
    }

    private fun clearPeerNotes(board: SudokuBoard, row: Int, col: Int, num: Int): SudokuBoard {
        var b = board
        val peers = mutableListOf<Pair<Int, Int>>()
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
