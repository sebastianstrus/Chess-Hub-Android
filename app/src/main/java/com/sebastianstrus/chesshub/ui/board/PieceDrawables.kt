package com.sebastianstrus.chesshub.ui.board

import androidx.annotation.DrawableRes
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.data.settings.PieceSet

private val drawables: Map<PieceSet, IntArray> = PieceSet.entries.associateWith(::drawablesOf)

@DrawableRes
fun PieceSet.drawable(piece: Piece): Int {
    val row = if (piece.color == PieceColor.WHITE) 0 else PieceKind.entries.size
    return drawables.getValue(this)[row + piece.kind.ordinal]
}

/** White pieces first, each colour in the order of [PieceKind]. */
private fun drawablesOf(set: PieceSet): IntArray = when (set) {
    PieceSet.CBURNETT -> intArrayOf(
        R.drawable.piece_cburnett_wk, R.drawable.piece_cburnett_wq,
        R.drawable.piece_cburnett_wr, R.drawable.piece_cburnett_wb,
        R.drawable.piece_cburnett_wn, R.drawable.piece_cburnett_wp,
        R.drawable.piece_cburnett_bk, R.drawable.piece_cburnett_bq,
        R.drawable.piece_cburnett_br, R.drawable.piece_cburnett_bb,
        R.drawable.piece_cburnett_bn, R.drawable.piece_cburnett_bp,
    )
    PieceSet.MERIDA -> intArrayOf(
        R.drawable.piece_merida_wk, R.drawable.piece_merida_wq,
        R.drawable.piece_merida_wr, R.drawable.piece_merida_wb,
        R.drawable.piece_merida_wn, R.drawable.piece_merida_wp,
        R.drawable.piece_merida_bk, R.drawable.piece_merida_bq,
        R.drawable.piece_merida_br, R.drawable.piece_merida_bb,
        R.drawable.piece_merida_bn, R.drawable.piece_merida_bp,
    )
    PieceSet.KOSAL -> intArrayOf(
        R.drawable.piece_kosal_wk, R.drawable.piece_kosal_wq,
        R.drawable.piece_kosal_wr, R.drawable.piece_kosal_wb,
        R.drawable.piece_kosal_wn, R.drawable.piece_kosal_wp,
        R.drawable.piece_kosal_bk, R.drawable.piece_kosal_bq,
        R.drawable.piece_kosal_br, R.drawable.piece_kosal_bb,
        R.drawable.piece_kosal_bn, R.drawable.piece_kosal_bp,
    )
    PieceSet.KANEO -> intArrayOf(
        R.drawable.piece_kaneo_wk, R.drawable.piece_kaneo_wq,
        R.drawable.piece_kaneo_wr, R.drawable.piece_kaneo_wb,
        R.drawable.piece_kaneo_wn, R.drawable.piece_kaneo_wp,
        R.drawable.piece_kaneo_bk, R.drawable.piece_kaneo_bq,
        R.drawable.piece_kaneo_br, R.drawable.piece_kaneo_bb,
        R.drawable.piece_kaneo_bn, R.drawable.piece_kaneo_bp,
    )
    PieceSet.CHESSNUT -> intArrayOf(
        R.drawable.piece_chessnut_wk, R.drawable.piece_chessnut_wq,
        R.drawable.piece_chessnut_wr, R.drawable.piece_chessnut_wb,
        R.drawable.piece_chessnut_wn, R.drawable.piece_chessnut_wp,
        R.drawable.piece_chessnut_bk, R.drawable.piece_chessnut_bq,
        R.drawable.piece_chessnut_br, R.drawable.piece_chessnut_bb,
        R.drawable.piece_chessnut_bn, R.drawable.piece_chessnut_bp,
    )
    PieceSet.CELTIC -> intArrayOf(
        R.drawable.piece_celtic_wk, R.drawable.piece_celtic_wq,
        R.drawable.piece_celtic_wr, R.drawable.piece_celtic_wb,
        R.drawable.piece_celtic_wn, R.drawable.piece_celtic_wp,
        R.drawable.piece_celtic_bk, R.drawable.piece_celtic_bq,
        R.drawable.piece_celtic_br, R.drawable.piece_celtic_bb,
        R.drawable.piece_celtic_bn, R.drawable.piece_celtic_bp,
    )
    PieceSet.FANTASY -> intArrayOf(
        R.drawable.piece_fantasy_wk, R.drawable.piece_fantasy_wq,
        R.drawable.piece_fantasy_wr, R.drawable.piece_fantasy_wb,
        R.drawable.piece_fantasy_wn, R.drawable.piece_fantasy_wp,
        R.drawable.piece_fantasy_bk, R.drawable.piece_fantasy_bq,
        R.drawable.piece_fantasy_br, R.drawable.piece_fantasy_bb,
        R.drawable.piece_fantasy_bn, R.drawable.piece_fantasy_bp,
    )
    PieceSet.RHOSGFX -> intArrayOf(
        R.drawable.piece_rhosgfx_wk, R.drawable.piece_rhosgfx_wq,
        R.drawable.piece_rhosgfx_wr, R.drawable.piece_rhosgfx_wb,
        R.drawable.piece_rhosgfx_wn, R.drawable.piece_rhosgfx_wp,
        R.drawable.piece_rhosgfx_bk, R.drawable.piece_rhosgfx_bq,
        R.drawable.piece_rhosgfx_br, R.drawable.piece_rhosgfx_bb,
        R.drawable.piece_rhosgfx_bn, R.drawable.piece_rhosgfx_bp,
    )
}
