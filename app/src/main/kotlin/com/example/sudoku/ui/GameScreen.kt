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
import com.example.sudoku.viewmodel.GameViewModel

@Composable
fun GameScreen(viewModel: GameViewModel) {
    // `collectAsState` turns the ViewModel's Flow into a Compose State.
    // Any time state changes, only the composables that read it recompose.
    val state by viewModel.state.collectAsState()

    // Show a congratulations dialog when the puzzle is solved
    if (state.isComplete) {
        WinDialog(onNewGame = { viewModel.newGame() })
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
            modifier = Modifier.padding(vertical = 12.dp)
        )

        SudokuGrid(
            board = state.board,
            selectedCell = state.selectedCell,
            onCellClick = { row, col -> viewModel.selectCell(row, col) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )

        NumberPad(
            onNumberClick = { num -> viewModel.enterNumber(num) },
            onClearClick  = { viewModel.clearCell() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        )

        Button(
            onClick = { viewModel.newGame() },
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text("New Game")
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
