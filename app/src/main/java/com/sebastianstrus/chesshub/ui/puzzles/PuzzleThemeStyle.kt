package com.sebastianstrus.chesshub.ui.puzzles

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient

/** How a category looks. */
@Immutable
class PuzzleThemeStyle(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:DrawableRes val icon: Int,
    color: Long,
    darkColor: Long,
) {
    val color = Color(color)
    val darkColor = Color(darkColor)
    val gradient: Brush = diagonalGradient(this.color, this.darkColor)
}

private val styles: Map<PuzzleTheme, PuzzleThemeStyle> = PuzzleTheme.entries.associateWith(::styleOf)

val PuzzleTheme.style: PuzzleThemeStyle get() = styles.getValue(this)

private fun styleOf(theme: PuzzleTheme): PuzzleThemeStyle = when (theme) {
    PuzzleTheme.MATE_IN_1 -> PuzzleThemeStyle(
        R.string.theme_mate_in_1, R.string.theme_mate_in_1_description, R.drawable.ic_bolt, 0xFFE8C96A, 0xFF8A6830,
    )
    PuzzleTheme.MATE_IN_2 -> PuzzleThemeStyle(
        R.string.theme_mate_in_2, R.string.theme_mate_in_2_description, R.drawable.ic_counter_2, 0xFFD4A853, 0xFF8A6020,
    )
    PuzzleTheme.MATE_IN_3 -> PuzzleThemeStyle(
        R.string.theme_mate_in_3, R.string.theme_mate_in_3_description, R.drawable.ic_counter_3, 0xFFA0B8D0, 0xFF5A7A9A,
    )
    PuzzleTheme.MATE_IN_4 -> PuzzleThemeStyle(
        R.string.theme_mate_in_4, R.string.theme_mate_in_4_description, R.drawable.ic_counter_4, 0xFF9A8FC0, 0xFF5A4A8A,
    )
    PuzzleTheme.MATE_IN_5 -> PuzzleThemeStyle(
        R.string.theme_mate_in_5, R.string.theme_mate_in_5_description, R.drawable.ic_counter_5, 0xFF7A6FA0, 0xFF3A2A6A,
    )
    PuzzleTheme.FORK -> PuzzleThemeStyle(
        R.string.theme_fork, R.string.theme_fork_description, R.drawable.ic_fork, 0xFF7EC88A, 0xFF3A7A48,
    )
    PuzzleTheme.PIN -> PuzzleThemeStyle(
        R.string.theme_pin, R.string.theme_pin_description, R.drawable.ic_pin, 0xFFE09060, 0xFF904020,
    )
    PuzzleTheme.SKEWER -> PuzzleThemeStyle(
        R.string.theme_skewer, R.string.theme_skewer_description, R.drawable.ic_skewer, 0xFF60B0D0, 0xFF2A6888,
    )
    PuzzleTheme.DISCOVERED_ATTACK -> PuzzleThemeStyle(
        R.string.theme_discovered_attack, R.string.theme_discovered_attack_description, R.drawable.ic_eye, 0xFFD080C0, 0xFF804080,
    )
    PuzzleTheme.DISCOVERED_CHECK -> PuzzleThemeStyle(
        R.string.theme_discovered_check, R.string.theme_discovered_check_description, R.drawable.ic_eye_alert, 0xFFD0609A, 0xFF80305A,
    )
    PuzzleTheme.DOUBLE_CHECK -> PuzzleThemeStyle(
        R.string.theme_double_check, R.string.theme_double_check_description, R.drawable.ic_asterisk_circle, 0xFFD8507A, 0xFF803048,
    )
    PuzzleTheme.SACRIFICE -> PuzzleThemeStyle(
        R.string.theme_sacrifice, R.string.theme_sacrifice_description, R.drawable.ic_flame, 0xFFE06060, 0xFF902020,
    )
    PuzzleTheme.BACK_RANK_MATE -> PuzzleThemeStyle(
        R.string.theme_back_rank_mate, R.string.theme_back_rank_mate_description, R.drawable.ic_arrow_down_to_line, 0xFFC0D070, 0xFF708030,
    )
    PuzzleTheme.HANGING_PIECE -> PuzzleThemeStyle(
        R.string.theme_hanging_piece, R.string.theme_hanging_piece_description, R.drawable.ic_warning, 0xFFE0A040, 0xFF906000,
    )
    PuzzleTheme.DEFLECTION -> PuzzleThemeStyle(
        R.string.theme_deflection, R.string.theme_deflection_description, R.drawable.ic_turn_right, 0xFF80C0B0, 0xFF307868,
    )
    PuzzleTheme.ATTRACTION -> PuzzleThemeStyle(
        R.string.theme_attraction, R.string.theme_attraction_description, R.drawable.ic_scope, 0xFFC89AD0, 0xFF704090,
    )
    PuzzleTheme.CLEARANCE -> PuzzleThemeStyle(
        R.string.theme_clearance, R.string.theme_clearance_description, R.drawable.ic_eraser, 0xFFA8D0C0, 0xFF487860,
    )
    PuzzleTheme.INTERMEZZO -> PuzzleThemeStyle(
        R.string.theme_intermezzo, R.string.theme_intermezzo_description, R.drawable.ic_cycle, 0xFF80B0D0, 0xFF305878,
    )
    PuzzleTheme.TRAPPED_PIECE -> PuzzleThemeStyle(
        R.string.theme_trapped_piece, R.string.theme_trapped_piece_description, R.drawable.ic_lock_square, 0xFFC0B080, 0xFF786030,
    )
    PuzzleTheme.CAPTURING_DEFENDER -> PuzzleThemeStyle(
        R.string.theme_capturing_defender, R.string.theme_capturing_defender_description, R.drawable.ic_target, 0xFFD08880, 0xFF904840,
    )
    PuzzleTheme.ZUGZWANG -> PuzzleThemeStyle(
        R.string.theme_zugzwang, R.string.theme_zugzwang_description, R.drawable.ic_lock, 0xFF909090, 0xFF404040,
    )
    PuzzleTheme.QUIET_MOVE -> PuzzleThemeStyle(
        R.string.theme_quiet_move, R.string.theme_quiet_move_description, R.drawable.ic_pause_circle, 0xFFA8B0C0, 0xFF5A6478,
    )
    PuzzleTheme.DEFENSIVE_MOVE -> PuzzleThemeStyle(
        R.string.theme_defensive_move, R.string.theme_defensive_move_description, R.drawable.ic_shield, 0xFF8FB0A0, 0xFF40685A,
    )
    PuzzleTheme.ADVANCED_PAWN -> PuzzleThemeStyle(
        R.string.theme_advanced_pawn, R.string.theme_advanced_pawn_description, R.drawable.ic_arrow_up_circle, 0xFFA8C878, 0xFF5A7A30,
    )
    PuzzleTheme.PROMOTION -> PuzzleThemeStyle(
        R.string.theme_promotion, R.string.theme_promotion_description, R.drawable.ic_star_circle, 0xFFD8C878, 0xFF807030,
    )
    PuzzleTheme.KINGSIDE_ATTACK -> PuzzleThemeStyle(
        R.string.theme_kingside_attack, R.string.theme_kingside_attack_description, R.drawable.ic_arrow_right_square,
        0xFFE08050, 0xFF904010,
    )
    PuzzleTheme.QUEENSIDE_ATTACK -> PuzzleThemeStyle(
        R.string.theme_queenside_attack, R.string.theme_queenside_attack_description, R.drawable.ic_arrow_left_square,
        0xFFC06090, 0xFF702050,
    )
    PuzzleTheme.EXPOSED_KING -> PuzzleThemeStyle(
        R.string.theme_exposed_king, R.string.theme_exposed_king_description, R.drawable.ic_shield_slash, 0xFFD07070, 0xFF904040,
    )
    PuzzleTheme.ATTACKING_F2_F7 -> PuzzleThemeStyle(
        R.string.theme_attacking_f2_f7, R.string.theme_attacking_f2_f7_description, R.drawable.ic_bolt_square, 0xFFE0906A, 0xFF90502A,
    )
    PuzzleTheme.OPERA_MATE -> PuzzleThemeStyle(
        R.string.theme_opera_mate, R.string.theme_opera_mate_description, R.drawable.ic_masks, 0xFFC08060, 0xFF7A4030,
    )
    PuzzleTheme.PILLSBURYS_MATE -> PuzzleThemeStyle(
        R.string.theme_pillsburys_mate, R.string.theme_pillsburys_mate_description, R.drawable.ic_flag_checkered, 0xFFA090C0, 0xFF5A4A80,
    )
    PuzzleTheme.PAWN_ENDGAME -> PuzzleThemeStyle(
        R.string.theme_pawn_endgame, R.string.theme_pawn_endgame_description, R.drawable.ic_triangle_small, 0xFFB8C8A0, 0xFF607850,
    )
    PuzzleTheme.ROOK_ENDGAME -> PuzzleThemeStyle(
        R.string.theme_rook_endgame, R.string.theme_rook_endgame_description, R.drawable.ic_columns, 0xFFB0A888, 0xFF6A5A38,
    )
    PuzzleTheme.BISHOP_ENDGAME -> PuzzleThemeStyle(
        R.string.theme_bishop_endgame, R.string.theme_bishop_endgame_description, R.drawable.ic_triangle, 0xFFC0A8D0, 0xFF6A4A80,
    )
    PuzzleTheme.KNIGHT_ENDGAME -> PuzzleThemeStyle(
        R.string.theme_knight_endgame, R.string.theme_knight_endgame_description, R.drawable.ic_hare, 0xFFD0B080, 0xFF8A6030,
    )
    PuzzleTheme.QUEEN_ENDGAME -> PuzzleThemeStyle(
        R.string.theme_queen_endgame, R.string.theme_queen_endgame_description, R.drawable.ic_crown, 0xFFE0A8C0, 0xFF904868,
    )
    PuzzleTheme.QUEEN_ROOK_ENDGAME -> PuzzleThemeStyle(
        R.string.theme_queen_rook_endgame, R.string.theme_queen_rook_endgame_description, R.drawable.ic_stack, 0xFFC0A0A8, 0xFF705058,
    )
    PuzzleTheme.OTHER_ENDGAME -> PuzzleThemeStyle(
        R.string.theme_other_endgame, R.string.theme_other_endgame_description, R.drawable.ic_question_diamond, 0xFFA0A8B0, 0xFF585F68,
    )
    PuzzleTheme.OPENING -> PuzzleThemeStyle(
        R.string.theme_opening, R.string.theme_opening_description, R.drawable.ic_book, 0xFFD9B382, 0xFF8F6B3A,
    )
    PuzzleTheme.OTHER_MIDDLEGAME -> PuzzleThemeStyle(
        R.string.theme_middlegame, R.string.theme_middlegame_description, R.drawable.ic_question_square, 0xFFA8A0B0, 0xFF5C5468,
    )
    PuzzleTheme.FAVORITES -> PuzzleThemeStyle(
        R.string.theme_favorites, R.string.theme_favorites_description, R.drawable.ic_heart, 0xFFE07080, 0xFFA03050,
    )
}
