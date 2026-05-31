package com.example.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sudoku.model.SudokuBoard

private val ColorBackground   = Color(0xFFFAFAFA)
private val ColorSelected     = Color(0xFFBBDEFB)  // light blue
private val ColorHighlight    = Color(0xFFE3F2FD)  // same row/col/box
private val ColorError        = Color(0xFFFFCDD2)  // light red
private val ColorGivenText    = Color(0xFF1A1A2E)
private val ColorUserText     = Color(0xFF1565C0)
private val ColorErrorText    = Color(0xFFB71C1C)

@Composable
fun SudokuGrid(
    board: SudokuBoard,
    selectedCell: Pair<Int, Int>?,
    onCellClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // BoxWithConstraints lets us make the grid perfectly square
    BoxWithConstraints(modifier = modifier.aspectRatio(1f)) {
        val cellSize: Dp = maxWidth / 9

        Column(Modifier.fillMaxSize()) {
            for (row in 0..8) {
                Row(Modifier.weight(1f)) {
                    for (col in 0..8) {
                        val cell = board.get(row, col)
                        val isSelected = selectedCell == row to col
                        val isRelated = selectedCell?.let { (sr, sc) ->
                            row == sr || col == sc || (row / 3 == sr / 3 && col / 3 == sc / 3)
                        } ?: false

                        val bgColor = when {
                            isSelected        -> ColorSelected
                            cell.isError      -> ColorError
                            isRelated         -> ColorHighlight
                            else              -> ColorBackground
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bgColor)
                                .cellBorder(row, col)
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
                }
            }
        }
    }
}

// Draw thin lines between all cells and thick lines between 3x3 boxes.
private fun Modifier.cellBorder(row: Int, col: Int): Modifier {
    val thick = 2.dp
    val thin  = 0.5.dp
    val boxColor  = Color(0xFF37474F)
    val lineColor = Color(0xFFBDBDBD)

    return this
        .border(width = thin, color = lineColor)
        .then(
            if (col % 3 == 0) Modifier.padding(start = thick) else Modifier
        )
        .then(
            if (row % 3 == 0) Modifier.padding(top = thick) else Modifier
        )
}
