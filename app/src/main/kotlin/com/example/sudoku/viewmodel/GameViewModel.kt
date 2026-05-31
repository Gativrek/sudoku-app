package com.example.sudoku.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.sudoku.data.GameRepository
import com.example.sudoku.engine.SudokuGenerator
import com.example.sudoku.engine.SudokuSolver
import com.example.sudoku.model.Cell
import com.example.sudoku.model.Difficulty
import com.example.sudoku.model.SudokuBoard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class GameState(
    val board: SudokuBoard = SudokuBoard(),
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val selectedCell: Pair<Int, Int>? = null,
    val isComplete: Boolean = false
)

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = GameRepository(app)

    private val _state = MutableStateFlow(GameState())
    val state = _state.asStateFlow()

    init {
        val saved = repository.loadGame()
        if (saved != null) {
            val (board, difficulty) = saved
            val validated = markErrors(board)
            _state.value = GameState(
                board      = validated,
                difficulty = difficulty,
                isComplete = checkComplete(validated)
            )
        } else {
            newGame(Difficulty.MEDIUM)
        }
    }

    fun newGame(difficulty: Difficulty) {
        repository.clearGame()
        val board = SudokuGenerator.generate(difficulty.clues)
        _state.value = GameState(board = board, difficulty = difficulty)
        repository.saveGame(board, difficulty)
    }

    fun selectCell(row: Int, col: Int) {
        _state.update { it.copy(selectedCell = row to col) }
    }

    fun enterNumber(num: Int) {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return

        val newBoard  = _state.value.board.set(row, col, cell.copy(value = num))
        val validated = markErrors(newBoard)
        val complete  = checkComplete(validated)
        _state.update { it.copy(board = validated, isComplete = complete) }
        repository.saveGame(validated, _state.value.difficulty)
    }

    fun clearCell() {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return

        val newBoard = _state.value.board.set(row, col, Cell())
        _state.update { it.copy(board = newBoard, isComplete = false) }
        repository.saveGame(newBoard, _state.value.difficulty)
    }

    private fun markErrors(board: SudokuBoard): SudokuBoard {
        var b = board
        for (r in 0..8) for (c in 0..8) {
            val cell = b.get(r, c)
            if (cell.value != 0 && !cell.isGiven) {
                val raw = Array(9) { row -> IntArray(9) { col -> b.get(row, col).value } }
                raw[r][c] = 0
                val conflict = !SudokuSolver.isValid(raw, r, c, cell.value)
                b = b.set(r, c, cell.copy(isError = conflict))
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
}
