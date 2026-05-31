package com.example.sudoku.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.sudoku.model.Difficulty
import com.example.sudoku.viewmodel.GameViewModel

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val state by viewModel.state.collectAsState()

    // Show a congratulations dialog when the puzzle is solved.
    if (state.isComplete) {
        WinDialog(onNewGame = { viewModel.newGame(state.difficulty) })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Sudoku",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // Difficulty selector — a segmented button row
        DifficultySelector(
            selected = state.difficulty,
            onSelect = { viewModel.newGame(it) }
        )

        SudokuGrid(
            board        = state.board,
            selectedCell = state.selectedCell,
            onCellClick  = { row, col -> viewModel.selectCell(row, col) },
            modifier     = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        NumberPad(
            onNumberClick    = { viewModel.enterNumber(it) },
            onClearClick     = { viewModel.clearCell() },
            isNoteMode       = state.isNoteMode,
            onNoteModeToggle = { viewModel.toggleNoteMode() },
            canUndo          = state.canUndo,
            onUndo           = { viewModel.undo() },
            modifier         = Modifier.fillMaxWidth()
        )

        Button(
            onClick  = { viewModel.newGame(state.difficulty) },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text("New Game")
        }
    }
}

// Three toggle buttons — one per difficulty level.
@Composable
private fun DifficultySelector(
    selected: Difficulty,
    onSelect: (Difficulty) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Difficulty.entries.forEach { diff ->
            val isSelected = diff == selected
            Button(
                onClick = { if (!isSelected) onSelect(diff) },
                colors  = ButtonDefaults.buttonColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                                     else            MaterialTheme.colorScheme.surfaceVariant,
                    contentColor   = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                     else            MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(diff.label, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun WinDialog(onNewGame: () -> Unit) {
    Dialog(onDismissRequest = {}) {
        Card(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Puzzle Solved!", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Great job!", color = Color.Gray)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onNewGame) {
                    Text("New Game")
                }
            }
        }
    }
}
