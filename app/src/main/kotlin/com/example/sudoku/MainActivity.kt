package com.example.sudoku

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.sudoku.ui.GameScreen
import com.example.sudoku.ui.MenuScreen
import com.example.sudoku.ui.theme.SudokuTheme
import com.example.sudoku.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.state.collectAsState()

            // Simple two-screen navigation. rememberSaveable survives rotation.
            var showMenu by rememberSaveable { mutableStateOf(true) }

            // Keep status-bar icon color in sync with the app theme:
            // SystemBarStyle.light = dark icons (for our light background),
            // SystemBarStyle.dark  = light icons (for the dark background).
            LaunchedEffect(state.isDarkMode) {
                enableEdgeToEdge(
                    statusBarStyle = if (state.isDarkMode)
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    else
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                )
            }

            // Pause the game clock while the menu is showing, resume in-game.
            LaunchedEffect(showMenu) {
                if (showMenu) viewModel.pauseTimer() else viewModel.resumeTimer()
            }

            SudokuTheme(darkTheme = state.isDarkMode) {
                Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    if (showMenu) {
                        MenuScreen(
                            state            = state,
                            onContinue       = { showMenu = false },
                            onNewGame        = { diff -> viewModel.newGame(diff); showMenu = false },
                            onDaily          = { viewModel.newDailyGame(); showMenu = false },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            onResetRecords   = { viewModel.resetBestTimes() }
                        )
                    } else {
                        // Hardware back returns to the menu instead of closing the app
                        BackHandler { showMenu = true }
                        GameScreen(
                            viewModel    = viewModel,
                            onBackToMenu = { showMenu = true }
                        )
                    }
                }
            }
        }
    }
}
