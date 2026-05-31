package com.example.sudoku.viewmodel

import androidx.lifecycle.ViewModel
import com.example.sudoku.engine.SudokuGenerator
import com.example.sudoku.engine.SudokuSolver
import com.example.sudoku.model.Cell
import com.example.sudoku.model.SudokuBoard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Everything the UI needs to render the current game.
data class GameState(
    val board: SudokuBoard = SudokuBoard(),
    val selectedCell: Pair<Int, Int>? = null,
    val isComplete: Boolean = false
)

// ViewModel survives configuration changes (e.g. screen rotation).
// It holds all game logic; the UI just sends events and reads state.
class GameViewModel : ViewModel() {

    private val _state = MutableStateFlow(GameState())
    val state = _state.asStateFlow()  // UI observes this read-only flow

    init { newGame() }

    fun newGame() {
        _state.value = GameState(board = SudokuGenerator.generate())
    }

    fun selectCell(row: Int, col: Int) {
        _state.update { it.copy(selectedCell = row to col) }
    }

    fun enterNumber(num: Int) {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return  // given cells are locked

        val newBoard = _state.value.board.set(row, col, cell.copy(value = num))
        val validated = markErrors(newBoard)
        _state.update { it.copy(board = validated, isComplete = checkComplete(validated)) }
    }

    fun clearCell() {
        val (row, col) = _state.value.selectedCell ?: return
        val cell = _state.value.board.get(row, col)
        if (cell.isGiven) return
        val newBoard = _state.value.board.set(row, col, Cell())
        _state.update { it.copy(board = newBoard, isComplete = false) }
    }

    // After every move, scan all non-given cells and flag any that conflict.
    private fun markErrors(board: SudokuBoard): SudokuBoard {
        var b = board
        for (r in 0..8) for (c in 0..8) {
            val cell = b.get(r, c)
            if (cell.value != 0 && !cell.isGiven) {
                // Temporarily blank the cell, then ask if placing its value is still valid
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
