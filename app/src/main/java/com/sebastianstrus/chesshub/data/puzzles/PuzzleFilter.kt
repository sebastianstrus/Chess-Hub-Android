package com.sebastianstrus.chesshub.data.puzzles

enum class SolvedFilter { ALL, UNSOLVED, SOLVED }

/** Rating bands of the list filter; both ends belong to the band. */
enum class RatingRange(val label: String, val min: Int, val max: Int) {
    ALL("", 0, 9999),
    BEGINNER("600-1200", 600, 1200),
    INTERMEDIATE("1200-1600", 1200, 1600),
    ADVANCED("1600-2000", 1600, 2000),
    EXPERT("2000-2400", 2000, 2400),
    MASTER("2400-2800", 2400, 2800),
    GRANDMASTER("2800+", 2800, 9999);

    operator fun contains(rating: Int): Boolean = rating in min..max
}

/** The filter of the puzzle lists. It is shared by every category until the app is closed. */
data class PuzzleFilter(
    val rating: RatingRange = RatingRange.ALL,
    val solved: SolvedFilter = SolvedFilter.ALL,
)
