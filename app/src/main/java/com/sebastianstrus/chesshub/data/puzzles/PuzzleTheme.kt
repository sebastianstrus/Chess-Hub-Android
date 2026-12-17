package com.sebastianstrus.chesshub.data.puzzles

/** Difficulty labels, shared by puzzle categories and ratings. */
enum class Difficulty {
    BEGINNER, INTERMEDIATE, ADVANCED, EXPERT, GRANDMASTER, VARIABLE, YOUR_PICKS;

    companion object {
        fun ofRating(rating: Int): Difficulty = when {
            rating < 1200 -> BEGINNER
            rating < 1500 -> INTERMEDIATE
            rating < 1800 -> ADVANCED
            rating < 2100 -> EXPERT
            else -> GRANDMASTER
        }
    }
}

/**
 * The categories of the app, mapped to the Lichess tags of the puzzle database.
 * Names, icons and colours live in `ui/puzzles/PuzzleThemeStyle.kt`.
 */
enum class PuzzleTheme(val key: String, val difficulty: Difficulty) {
    // Checkmates
    MATE_IN_1("mateIn1", Difficulty.BEGINNER),
    MATE_IN_2("mateIn2", Difficulty.INTERMEDIATE),
    MATE_IN_3("mateIn3", Difficulty.ADVANCED),
    MATE_IN_4("mateIn4", Difficulty.EXPERT),
    MATE_IN_5("mateIn5", Difficulty.EXPERT),

    // Tactical motifs
    FORK("fork", Difficulty.INTERMEDIATE),
    PIN("pin", Difficulty.INTERMEDIATE),
    SKEWER("skewer", Difficulty.ADVANCED),
    DISCOVERED_ATTACK("discoveredAttack", Difficulty.ADVANCED),
    DISCOVERED_CHECK("discoveredCheck", Difficulty.ADVANCED),
    DOUBLE_CHECK("doubleCheck", Difficulty.EXPERT),
    SACRIFICE("sacrifice", Difficulty.ADVANCED),
    BACK_RANK_MATE("backRankMate", Difficulty.BEGINNER),
    HANGING_PIECE("hangingPiece", Difficulty.BEGINNER),
    DEFLECTION("deflection", Difficulty.INTERMEDIATE),
    ATTRACTION("attraction", Difficulty.ADVANCED),
    CLEARANCE("clearance", Difficulty.ADVANCED),
    INTERMEZZO("intermezzo", Difficulty.ADVANCED),
    TRAPPED_PIECE("trappedPiece", Difficulty.INTERMEDIATE),
    CAPTURING_DEFENDER("capturingDefender", Difficulty.ADVANCED),
    ZUGZWANG("zugzwang", Difficulty.EXPERT),
    QUIET_MOVE("quietMove", Difficulty.ADVANCED),
    DEFENSIVE_MOVE("defensiveMove", Difficulty.INTERMEDIATE),
    ADVANCED_PAWN("advancedPawn", Difficulty.INTERMEDIATE),
    PROMOTION("promotion", Difficulty.INTERMEDIATE),
    KINGSIDE_ATTACK("kingsideAttack", Difficulty.ADVANCED),
    QUEENSIDE_ATTACK("queensideAttack", Difficulty.ADVANCED),
    EXPOSED_KING("exposedKing", Difficulty.ADVANCED),
    ATTACKING_F2_F7("attackingF2F7", Difficulty.INTERMEDIATE),
    OPERA_MATE("operaMate", Difficulty.ADVANCED),
    PILLSBURYS_MATE("pillsburysMate", Difficulty.ADVANCED),

    // Endgames
    PAWN_ENDGAME("pawnEndgame", Difficulty.VARIABLE),
    ROOK_ENDGAME("rookEndgame", Difficulty.VARIABLE),
    BISHOP_ENDGAME("bishopEndgame", Difficulty.VARIABLE),
    KNIGHT_ENDGAME("knightEndgame", Difficulty.VARIABLE),
    QUEEN_ENDGAME("queenEndgame", Difficulty.VARIABLE),
    QUEEN_ROOK_ENDGAME("queenRookEndgame", Difficulty.VARIABLE),
    OTHER_ENDGAME("otherEndgame", Difficulty.VARIABLE),

    // Game phases
    OPENING("opening", Difficulty.VARIABLE),
    OTHER_MIDDLEGAME("otherMiddlegame", Difficulty.VARIABLE),

    // Special
    FAVORITES("", Difficulty.YOUR_PICKS);

    /** Everything except Mate in 1 and the player's own favourites needs a premium subscription. */
    val isPremium: Boolean get() = this != MATE_IN_1 && this != FAVORITES

    companion object {
        /** Categories on the Home screen. */
        val featured = listOf(MATE_IN_1, MATE_IN_2, MATE_IN_3, MATE_IN_4, FORK, PIN, SACRIFICE, BACK_RANK_MATE)

        /** Categories in the library; favourites have a tab of their own. */
        val browsable = entries - FAVORITES

        /**
         * Tags that count as a specific motif. Endgame and middlegame puzzles without any of them
         * go to "Other Endgame" and "Middlegame".
         */
        val specificKeys: Set<String> =
            (entries - setOf(OPENING, OTHER_ENDGAME, OTHER_MIDDLEGAME, FAVORITES)).mapTo(hashSetOf()) { it.key }

        private val byKey = browsable.associateBy { it.key }

        fun fromKey(key: String): PuzzleTheme? = byKey[key]
    }
}
