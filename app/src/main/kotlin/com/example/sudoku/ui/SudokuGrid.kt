package com.example.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sudoku.model.SudokuBoard

private val ColorBackground   = Color(0xFFFAFAFA)
private val ColorSelected     = Color(0xFFBBDEFB)  // selected cell — blue
private val ColorHighlight    = Color(0xFFE3F2FD)  // same row/col/box — light blue
private val ColorSameNumber   = Color(0xFFC8E6C9)  // same digit elsewhere — green
private val ColorError        = Color(0xFFFFCDD2)  // conflict — red
private val ColorGivenText    = Color(0xFF1A1A2E)
private val ColorUserText     = Color(0xFF1565C0)
private val ColorErrorText    = Color(0xFFB71C1C)
private val ColorBoxBorder    = Color(0xFF263238)
private val ColorCellBorder   = Color(0xFFBDBDBD)

@Composable
fun SudokuGrid(
    board: SudokuBoard,
    selectedCell: Pair<Int, Int>?,
    onCellClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // The digit shown in the selected cell — used to highlight matching numbers.
    val selectedValue = selectedCell?.let { (r, c) -> board.get(r, c).value } ?: 0

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .border(3.dp, ColorBoxBorder)
    ) {
        Column(Modifier.fillMaxSize()) {
            for (boxRow in 0..2) {
                Row(Modifier.weight(1f)) {
                    for (boxCol in 0..2) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(2.dp, ColorBoxBorder)
                        ) {
                            Column(Modifier.fillMaxSize()) {
                                for (cellRow in 0..2) {
                                    Row(Modifier.weight(1f)) {
                                        for (cellCol in 0..2) {
                                            val row = boxRow * 3 + cellRow
                                            val col = boxCol * 3 + cellCol
                                            SudokuCell(
                                                board        = board,
                                                row          = row,
                                                col          = col,
                                                selectedCell = selectedCell,
                                                selectedValue = selectedValue,
                                                onCellClick  = onCellClick,
                                                modifier     = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SudokuCell(
    board: SudokuBoard,
    row: Int,
    col: Int,
    selectedCell: Pair<Int, Int>?,
    selectedValue: Int,
    onCellClick: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cell       = board.get(row, col)
    val isSelected = selectedCell == row to col
    val isRelated  = selectedCell?.let { (sr, sc) ->
        row == sr || col == sc || (row / 3 == sr / 3 && col / 3 == sc / 3)
    } ?: false
    // Highlight cells whose digit matches the selected cell's digit (if non-zero).
    val isSameNumber = !isSelected && selectedValue != 0 && cell.value == selectedValue

    // Priority order: selected > error > same-number > related > default
    val bgColor = when {
        isSelected   -> ColorSelected
        cell.isError -> ColorError
        isSameNumber -> ColorSameNumber
        isRelated    -> ColorHighlight
        else         -> ColorBackground
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(bgColor)
            .border(0.5.dp, ColorCellBorder)
            .clickable { onCellClick(row, col) }
    ) {
        if (cell.value != 0) {
            Text(
                text = cell.value.toString(),
                fontSize = 20.sp,
                fontWeight = if (cell.isGiven) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    cell.isError -> ColorErrorText
                    cell.isGiven -> ColorGivenText
                    else         -> ColorUserText
                }
            )
        }
    }
}
