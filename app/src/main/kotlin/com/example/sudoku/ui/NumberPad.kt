package com.example.sudoku.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sudoku.model.Difficulty

@Composable
fun NumberPad(
    onNumberClick: (Int) -> Unit,
    onClearClick: () -> Unit,
    isNoteMode: Boolean,
    onNoteModeToggle: () -> Unit,
    canUndo: Boolean,
    onUndo: () -> Unit,
    completedDigits: Set<Int>,      // buttons for these are grayed out
    difficulty: Difficulty,
    onAutoFill: () -> Unit,         // only shown on Easy
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {

        // Row 1: digit buttons 1–9
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (n in 1..9) {
                val isComplete = n in completedDigits
                Button(
                    onClick  = { onNumberClick(n) },
                    enabled  = !isComplete,
                    modifier = Modifier.weight(1f).aspectRatio(0.8f),
                    shape    = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor         = if (isNoteMode) Color(0xFF546E7A) else Color(0xFF1565C0),
                        disabledContainerColor = Color(0xFFE0E0E0)
                    )
                ) {
                    Text(n.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold,
                         color = if (isComplete) Color(0xFF9E9E9E) else Color.White)
                }
            }
        }

        // Row 2: Undo | Clear | Notes toggle
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onUndo, enabled = canUndo,
                           modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                Text("↩ Undo", fontSize = 14.sp)
            }
            OutlinedButton(onClick = onClearClick,
                           modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) {
                Text("Clear", fontSize = 14.sp)
            }
            if (isNoteMode) {
                Button(onClick = onNoteModeToggle, modifier = Modifier.weight(1f),
                       shape = RoundedCornerShape(8.dp),
                       colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF546E7A))) {
                    Text("✏ On", fontSize = 14.sp)
                }
            } else {
                OutlinedButton(onClick = onNoteModeToggle, modifier = Modifier.weight(1f),
                               shape = RoundedCornerShape(8.dp)) {
                    Text("✏ Notes", fontSize = 14.sp)
                }
            }
        }

        // Row 3: Auto-fill (Easy only)
        if (difficulty == Difficulty.EASY) {
            OutlinedButton(
                onClick  = onAutoFill,
                modifier = Modifier.fillMaxWidth(),
                shape    = RoundedCornerShape(8.dp)
            ) {
                Text("Auto-fill Candidates", fontSize = 14.sp)
            }
        }
    }
}
