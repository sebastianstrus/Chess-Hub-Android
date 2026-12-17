package com.sebastianstrus.chesshub.data.settings

import kotlinx.serialization.Serializable

enum class BoardTheme(val lightSquare: Long, val darkSquare: Long) {
    CLASSIC(0xFFEEEED2, 0xFF769656),
    WOOD(0xFFF0D9B5, 0xFFB58863),
    WALNUT(0xFFDCC7A1, 0xFF8B6B4A),
    BLUE(0xFFD9E2EA, 0xFF6B8EAD),
    TOURNAMENT(0xFFE8E5D0, 0xFF5B7653),
    MIDNIGHT(0xFFCBD5E1, 0xFF4A5568),
}

enum class PieceSet { CBURNETT, MERIDA, KOSAL, KANEO, CHESSNUT, CELTIC, FANTASY, RHOSGFX }

/** Everything the user can choose. */
@Serializable
data class AppSettings(
    val hasSeenOnboarding: Boolean = false,
    val soundEnabled: Boolean = true,
    val failureSoundEnabled: Boolean = true,
    val successSoundEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    /** Minutes after midnight. */
    val dailyReminderTime: Int = 9 * 60,
    val boardTheme: BoardTheme = BoardTheme.WOOD,
    val pieceSet: PieceSet = PieceSet.CBURNETT,
    val autoAdvance: Boolean = false,
    val arLightsOn: Boolean = false,
    val arFlatPieces: Boolean = false,
)
