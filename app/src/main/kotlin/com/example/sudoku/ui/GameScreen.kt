package com.example.sudoku.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.sudoku.model.Difficulty
import com.example.sudoku.viewmodel.GameViewModel

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val state by viewModel.state.collectAsState()

    // Pause the timer when the app goes to background, resume when it returns.
    // DisposableEffect re-runs whenever lifecycleOwner changes (practically never),
    // and cleans up the observer when the composable leaves the tree.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE  -> viewModel.pauseTimer()
                Lifecycle.Event.ON_RESUME -> viewModel.resumeTimer()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (state.isComplete) {
        WinDialog(
            elapsedSeconds = state.elapsedSeconds,
            onNewGame      = { viewModel.newGame(state.difficulty) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar: title + timer side by side
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Text(
                text       = "Sudoku",
                fontSize   = 28.sp,
                fontWeight = FontWeight.Bold
            )
            TimerDisplay(seconds = state.elapsedSeconds)
        }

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

// Formats seconds as MM:SS and renders it as a monospaced-width text
// so the layout doesn't shift as digits change.
@Composable
private fun TimerDisplay(seconds: Int) {
    val minutes = seconds / 60
    val secs    = seconds % 60
    Text(
        text       = "%02d:%02d".format(minutes, secs),
        fontSize   = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color      = Color(0xFF37474F)
    )
}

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
private fun WinDialog(elapsedSeconds: Int, onNewGame: () -> Unit) {
    val minutes = elapsedSeconds / 60
    val secs    = elapsedSeconds % 60
    Dialog(onDismissRequest = {}) {
        Card(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Puzzle Solved!", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    text  = "Time: %02d:%02d".format(minutes, secs),
                    fontSize = 18.sp,
                    color = Color(0xFF1565C0)
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onNewGame) { Text("New Game") }
            }
        }
    }
}
