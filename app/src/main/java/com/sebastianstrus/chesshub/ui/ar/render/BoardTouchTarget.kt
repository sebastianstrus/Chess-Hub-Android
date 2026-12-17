package com.sebastianstrus.chesshub.ui.ar.render

/** What fingers can do with the board. Positions are in pixels. */
interface BoardTouchTarget {
    fun tap(x: Float, y: Float)
    fun startDrag(x: Float, y: Float)
    fun drag(x: Float, y: Float)

    /** Two fingers have moved apart by the factor [zoom] and turned clockwise by [turn], in radians. */
    fun transform(zoom: Float, turn: Float)
}
