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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sudoku.model.SudokuBoard

private val ColorBackground = Color(0xFFFAFAFA)
private val ColorSelected   = Color(0xFFBBDEFB)
private val ColorHighlight  = Color(0xFFE3F2FD)
private val ColorSameNumber = Color(0xFFC8E6C9)
private val ColorError      = Color(0xFFFFCDD2)
private val ColorGivenText  = Color(0xFF1A1A2E)
private val ColorUserText   = Color(0xFF1565C0)
private val ColorErrorText  = Color(0xFFB71C1C)
private val ColorNoteText   = Color(0xFF757575)
private val ColorBoxBorder  = Color(0xFF263238)
private val ColorCellBorder = Color(0xFFBDBDBD)

@Composable
fun SudokuGrid(
    board: SudokuBoard,
    selectedCell: Pair<Int, Int>?,
    onCellClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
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
                                                board         = board,
                                                row           = row,
                                                col           = col,
                                                selectedCell  = selectedCell,
                                                selectedValue = selectedValue,
                                                onCellClick   = onCellClick,
                                                modifier      = Modifier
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
    val cell         = board.get(row, col)
    val isSelected   = selectedCell == row to col
    val isRelated    = selectedCell?.let { (sr, sc) ->
        row == sr || col == sc || (row / 3 == sr / 3 && col / 3 == sc / 3)
    } ?: false
    val isSameNumber = !isSelected && selectedValue != 0 && cell.value == selectedValue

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
        when {
            // A confirmed digit fills the cell normally.
            cell.value != 0 -> {
                Text(
                    text       = cell.value.toString(),
                    fontSize   = 20.sp,
                    fontWeight = if (cell.isGiven) FontWeight.Bold else FontWeight.Normal,
                    color      = when {
                        cell.isError -> ColorErrorText
                        cell.isGiven -> ColorGivenText
                        else         -> ColorUserText
                    }
                )
            }
            // Pencil notes: render as a 3×3 mini-grid of digits 1–9.
            cell.notes.isNotEmpty() -> {
                NoteGrid(notes = cell.notes)
            }
        }
    }
}

// Renders digits 1–9 in a 3×3 layout inside an empty cell.
// Each position is either the digit (if noted) or blank.
@Composable
private fun NoteGrid(notes: Set<Int>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        for (noteRow in 0..2) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                for (noteCol in 0..2) {
                    val digit = noteRow * 3 + noteCol + 1  // 1..9
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        if (digit in notes) {
                            Text(
                                text      = digit.toString(),
                                fontSize  = 8.sp,
                                color     = ColorNoteText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
