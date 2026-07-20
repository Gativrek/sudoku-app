package com.example.sudoku.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sudoku.model.Difficulty
import com.example.sudoku.viewmodel.GameState

@Composable
fun MenuScreen(
    state: GameState,
    onContinue: () -> Unit,
    onNewGame: (Difficulty) -> Unit,
    onDaily: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onResetRecords: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title            = { Text("Reset best times?") },
            text             = { Text("This clears all recorded best times. It can't be undone.") },
            confirmButton    = {
                TextButton(onClick = { onResetRecords(); showResetConfirm = false }) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Dark mode toggle pinned top-right
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(
                onClick = onToggleDarkMode,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text(if (state.isDarkMode) "☀" else "🌙", fontSize = 16.sp)
            }
        }

        Spacer(Modifier.weight(0.6f))

        Text("Sudoku", fontSize = 44.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(32.dp))

        // Continue the game in progress
        if (!state.isComplete) {
            Button(
                onClick  = onContinue,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    "Continue  —  ${if (state.isDaily) "Daily" else state.difficulty.label}" +
                        "  %02d:%02d".format(state.elapsedSeconds / 60, state.elapsedSeconds % 60),
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.height(20.dp))
        }

        Text("New Game", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Difficulty.entries.forEach { diff ->
                OutlinedButton(
                    onClick  = { onNewGame(diff) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(diff.label, fontSize = 14.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Daily challenge — shows a check once today's is done
        Button(
            onClick  = onDaily,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A))
        ) {
            Text(
                if (state.dailyCompletedToday) "Daily Challenge  ✓" else "Daily Challenge",
                fontSize = 15.sp
            )
        }

        Spacer(Modifier.height(28.dp))

        // Records card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Best Times", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    TextButton(
                        onClick = { showResetConfirm = true },
                        enabled = state.bestTimes.isNotEmpty()
                    ) {
                        Text("Reset", fontSize = 12.sp,
                             color = if (state.bestTimes.isNotEmpty())
                                         MaterialTheme.colorScheme.error
                                     else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Difficulty.entries.forEach { diff ->
                    val t = state.bestTimes[diff]
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(diff.label, fontSize = 14.sp,
                             color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (t != null) "%02d:%02d".format(t / 60, t % 60) else "--:--",
                            fontSize = 14.sp, fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
    }
}
