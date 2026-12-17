package com.sebastianstrus.chesshub.ui.puzzles

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme

/** Tags of the puzzle database that are not a category of their own. */
private val tagNames = mapOf(
    "advantage" to R.string.tag_advantage,
    "crushing" to R.string.tag_crushing,
    "equality" to R.string.tag_equality,
    "master" to R.string.tag_master,
    "masterVsMaster" to R.string.tag_master_vs_master,
    "superGM" to R.string.tag_super_gm,
    "short" to R.string.tag_short,
    "long" to R.string.tag_long,
    "veryLong" to R.string.tag_very_long,
    "oneMove" to R.string.tag_one_move,
    "castling" to R.string.tag_castling,
    "enPassant" to R.string.tag_en_passant,
    "interference" to R.string.tag_interference,
    "collinearMove" to R.string.tag_collinear_move,
    "underPromotion" to R.string.tag_under_promotion,
    "mate" to R.string.tag_mate,
    "hookMate" to R.string.tag_hook_mate,
    "anastasiaMate" to R.string.tag_anastasia_mate,
    "arabianMate" to R.string.tag_arabian_mate,
    "balestraMate" to R.string.tag_balestra_mate,
    "blindSwineMate" to R.string.tag_blind_swine_mate,
    "bodenMate" to R.string.tag_boden_mate,
    "cornerMate" to R.string.tag_corner_mate,
    "doubleBishopMate" to R.string.tag_double_bishop_mate,
    "dovetailMate" to R.string.tag_dovetail_mate,
    "epauletteMate" to R.string.tag_epaulette_mate,
    "killBoxMate" to R.string.tag_kill_box_mate,
    "morphysMate" to R.string.tag_morphys_mate,
    "smotheredMate" to R.string.tag_smothered_mate,
    "swallowstailMate" to R.string.tag_swallowstail_mate,
    "triangleMate" to R.string.tag_triangle_mate,
    "vukovicMate" to R.string.tag_vukovic_mate,
    "endgame" to R.string.tag_endgame,
    "middlegame" to R.string.theme_middlegame,
    "xRayAttack" to R.string.tag_x_ray_attack,
)

/** The name of a Lichess tag such as "backRankMate" in the user's language. */
@Composable
fun puzzleTagName(tag: String): String {
    val resource = PuzzleTheme.fromKey(tag)?.style?.title ?: tagNames[tag]
    return if (resource != null) stringResource(resource) else splitWords(tag)
}

/** Makes a tag that the app does not know yet readable: "someNewTag2" becomes "Some New Tag 2". */
internal fun splitWords(tag: String): String =
    tag.replace(Regex("(?<=[a-z])(?=[A-Z])|(?<=[A-Za-z])(?=[0-9])|(?<=[0-9])(?=[A-Za-z])"), " ")
        .replaceFirstChar(Char::uppercaseChar)
