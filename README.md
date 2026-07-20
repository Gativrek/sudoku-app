# Sudoku

A free, ad-free, annoyance-free Sudoku app for Android. No accounts, no
tracking, no internet permission — just sudoku.

Built with Kotlin and Jetpack Compose.

## Features

- Three difficulties (Easy / Medium / Hard) plus a seeded **daily puzzle**
  (same puzzle for everyone, every day)
- Pencil notes with **auto-clear** — placing a digit removes it from notes
  in the same row, column, and box
- Smart hints that solve the board and fill one correct cell
- Real-time error highlighting (toggleable; off by default on Hard)
- Auto-fill candidates (Easy mode)
- Undo, pause, timer, and best times per difficulty
- Auto-save — close the app mid-puzzle, resume exactly where you left off
- Dark mode
- Digit buttons gray out when all nine are placed

## Building

```
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. Open the project in
Android Studio to run it on an emulator or device.

Requires JDK 17. `minSdk 26` (Android 8.0), `targetSdk 34`.

## Architecture

```
model/      Cell, SudokuBoard (immutable), Difficulty
engine/     Backtracking solver + puzzle generator (seedable RNG)
data/       GameRepository — SharedPreferences persistence
viewmodel/  GameViewModel — all game logic, single StateFlow
ui/         Compose screens: menu, game, grid, number pad
```

The board is immutable — every move produces a new `SudokuBoard`, which is
what makes Compose recomposition, undo history, and auto-save straightforward.

## License

[MIT](LICENSE)
