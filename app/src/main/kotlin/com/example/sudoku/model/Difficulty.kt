package com.example.sudoku.model

// clues = how many digits remain visible after generation.
// Fewer clues = harder puzzle.
enum class Difficulty(val label: String, val clues: Int) {
    EASY   ("Easy",   46),
    MEDIUM ("Medium", 35),
    HARD   ("Hard",   28)
}
