package com.sebastianstrus.chesshub.chess

/** A board square, 0 = a1, 1 = b1 … 63 = h8. */
@JvmInline
value class Square(val index: Int) {
    val file: Int get() = index and 7
    val rank: Int get() = index shr 3

    /** a1 is a dark square. */
    val isLight: Boolean get() = (file + rank) % 2 == 1

    val name: String get() = "${'a' + file}${'1' + rank}"

    override fun toString(): String = name

    companion object {
        val all: List<Square> = List(64) { Square(it) }

        fun of(file: Int, rank: Int): Square = Square(rank * 8 + file)

        /** Parses "e4"; null for anything that is not a square. */
        fun parse(name: String): Square? {
            if (name.length != 2) return null
            val file = name[0] - 'a'
            val rank = name[1] - '1'
            return if (file in 0..7 && rank in 0..7) of(file, rank) else null
        }
    }
}
