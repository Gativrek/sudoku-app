package com.example.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
fun GameScreen(
    viewModel: GameViewModel,
    onBackToMenu: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    // Pause timer when app is backgrounded; resume when it returns.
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

    if (state.showWinDialog) {
        WinDialog(
            elapsedSeconds = state.elapsedSeconds,
            isNewBest      = state.isNewBestTime,
            bestTimes      = state.bestTimes,
            difficulty     = state.difficulty,
            isDaily        = state.isDaily,
            onNewGame      = { viewModel.newGame(state.difficulty) },
            onDismiss      = { viewModel.dismissWinDialog() }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── Top bar: back | difficulty label | timer | pause ─────────────────
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBackToMenu,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text("←", fontSize = 16.sp)
                }
                Text(
                    text = if (state.isDaily) "Daily" else state.difficulty.label,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerDisplay(seconds = state.elapsedSeconds, isPaused = state.isPaused)
                OutlinedButton(
                    onClick = { viewModel.togglePause() },
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text(if (state.isPaused) "▶" else "⏸", fontSize = 14.sp)
                }
            }
        }

        // ── Error toggle ─────────────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Show errors",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // No size modifier — Material3's Switch needs its full touch target
            // to receive taps reliably.
            Switch(
                checked         = state.showErrors,
                onCheckedChange = { viewModel.toggleShowErrors() }
            )
        }

        // ── Grid (with pause overlay) ────────────────────────────────────────
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            SudokuGrid(
                board        = state.board,
                selectedCell = state.selectedCell,
                hintCell     = state.hintCell,
                showErrors   = state.showErrors,
                onCellClick  = { r, c -> viewModel.selectCell(r, c) }
            )
            if (state.isPaused) PauseOverlay { viewModel.togglePause() }
        }

        // ── Hint + New Game row ──────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick  = { viewModel.requestHint() },
                modifier = Modifier.weight(1f),
                enabled  = !state.isComplete && !state.isPaused
            ) { Text("💡 Hint", fontSize = 14.sp) }

            Button(
                onClick  = { viewModel.newGame(state.difficulty) },
                modifier = Modifier.weight(1f)
            ) { Text("New Game", fontSize = 14.sp) }
        }

        // ── Number pad ───────────────────────────────────────────────────────
        NumberPad(
            onNumberClick    = { viewModel.enterNumber(it) },
            onClearClick     = { viewModel.clearCell() },
            isNoteMode       = state.isNoteMode,
            onNoteModeToggle = { viewModel.toggleNoteMode() },
            canUndo          = state.canUndo,
            onUndo           = { viewModel.undo() },
            completedDigits  = state.completedDigits,
            difficulty       = state.difficulty,
            onAutoFill       = { viewModel.autoFillCandidates() },
            modifier         = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PauseOverlay(onResume: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable { onResume() }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⏸", fontSize = 48.sp)
            Spacer(Modifier.height(8.dp))
            Text("Tap to resume", color = Color.White, fontSize = 18.sp)
        }
    }
}

@Composable
private fun TimerDisplay(seconds: Int, isPaused: Boolean) {
    Text(
        text       = "%02d:%02d".format(seconds / 60, seconds % 60),
        fontSize   = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color      = if (isPaused) Color(0xFF9E9E9E)
                     else MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun WinDialog(
    elapsedSeconds: Int,
    isNewBest: Boolean,
    bestTimes: Map<Difficulty, Int>,
    difficulty: Difficulty,
    isDaily: Boolean,
    onNewGame: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (isDaily) "Daily Solved! 🎉" else "Puzzle Solved!",
                    fontSize = 22.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Time: %02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                    fontSize = 18.sp, color = Color(0xFF1565C0)
                )
                if (isNewBest) {
                    Spacer(Modifier.height(4.dp))
                    Text("🏆 New best!", fontSize = 15.sp, color = Color(0xFFF57F17),
                         fontWeight = FontWeight.Bold)
                }
                if (bestTimes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    Difficulty.entries.forEach { d ->
                        val t = bestTimes[d]
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(d.label, fontSize = 13.sp)
                            Text(
                                if (t != null) "%02d:%02d".format(t / 60, t % 60) else "--:--",
                                fontSize = 13.sp,
                                color = if (d == difficulty && isNewBest) Color(0xFFF57F17)
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text("Close") }
                    if (!isDaily) {
                        Button(onClick = onNewGame) { Text("New Game") }
                    }
                }
                if (isDaily) {
                    Spacer(Modifier.height(8.dp))
                    Text("Come back tomorrow for a new daily!",
                         fontSize = 12.sp,
                         color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
