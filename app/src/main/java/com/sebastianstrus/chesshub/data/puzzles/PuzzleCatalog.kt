package com.sebastianstrus.chesshub.data.puzzles

import java.util.BitSet

/**
 * All puzzles, kept in flat arrays instead of a hundred thousand objects. That loads several times
 * faster and needs a fraction of the memory; [Puzzle] objects are created only for what is on screen.
 */
class PuzzleCatalog private constructor(
    /** For each puzzle: id, FEN and moves, separated by line breaks. */
    private val text: ByteArray,
    private val textEnds: IntArray,
    private val ratings: ShortArray,
    private val popularities: ByteArray,
    private val tagNames: Array<String>,
    private val tags: ByteArray,
    private val tagEnds: IntArray,
) {
    val size: Int get() = ratings.size

    /** Open-addressing hash table from puzzle id to index + 1. */
    private val idTable = IntArray(Integer.highestOneBit(maxOf(size, 1)) * 4)

    private val themeOfTag = tagNames.map { PuzzleTheme.fromKey(it) }
    private val isSpecificTag = BooleanArray(tagNames.size) { tagNames[it] in PuzzleTheme.specificKeys }
    private val endgameTag = tagNames.indexOf("endgame")
    private val middlegameTag = tagNames.indexOf("middlegame")

    private val byTheme: Map<PuzzleTheme, IntArray>

    init {
        for (index in 0 until size) {
            var slot = hashOfId(index)
            while (idTable[slot] != 0) slot = (slot + 1) and (idTable.size - 1)
            idTable[slot] = index + 1
        }
        val groups = PuzzleTheme.browsable.associateWith { IntArrayBuilder() }
        for (index in 0 until size) forEachTheme(index) { groups.getValue(it).add(index) }
        byTheme = groups.mapValues { (_, builder) -> builder.toArray() }
    }

    operator fun get(index: Int): Puzzle {
        val start = textStart(index)
        val (id, fen, moves) = String(text, start, textEnds[index] - start, Charsets.US_ASCII).split('\n')
        return Puzzle(
            id = id,
            fen = fen,
            moves = moves.split(' '),
            rating = ratings[index].toInt(),
            popularity = popularities[index].toInt(),
            themes = List(tagEnds[index] - tagStart(index)) { tagNames[tags[tagStart(index) + it].toInt() and 0xFF] },
        )
    }

    fun id(index: Int): String {
        val start = textStart(index)
        var end = start
        while (text[end] != SEPARATOR) end++
        return String(text, start, end - start, Charsets.US_ASCII)
    }

    fun rating(index: Int): Int = ratings[index].toInt()

    /** Puzzles of a category, in the order of the database. Favourites are not a property of the catalogue. */
    fun indices(theme: PuzzleTheme): IntArray = byTheme[theme] ?: IntArray(0)

    /** Calls [action] with every category the puzzle belongs to. */
    fun forEachTheme(index: Int, action: (PuzzleTheme) -> Unit) {
        var isSpecific = false
        var inEndgame = false
        var inMiddlegame = false
        for (i in tagStart(index) until tagEnds[index]) {
            val tag = tags[i].toInt() and 0xFF
            themeOfTag[tag]?.let(action)
            isSpecific = isSpecific || isSpecificTag[tag]
            inEndgame = inEndgame || tag == endgameTag
            inMiddlegame = inMiddlegame || tag == middlegameTag
        }
        if (!isSpecific) {
            if (inEndgame) action(PuzzleTheme.OTHER_ENDGAME)
            if (inMiddlegame) action(PuzzleTheme.OTHER_MIDDLEGAME)
        }
    }

    /** Index of the puzzle with exactly this id, or -1. */
    fun indexOf(id: String): Int {
        if (size == 0) return -1
        var slot = hash(id)
        while (idTable[slot] != 0) {
            val index = idTable[slot] - 1
            if (hasId(index, id, ignoreCase = false)) return index
            slot = (slot + 1) and (idTable.size - 1)
        }
        return -1
    }

    /** Finds a puzzle by what the user typed: surrounding spaces and letter case do not matter. */
    fun search(input: String): Puzzle? {
        val id = input.trim()
        if (id.isEmpty()) return null
        val exact = indexOf(id)
        if (exact >= 0) return get(exact)
        return (0 until size).firstOrNull { hasId(it, id, ignoreCase = true) }?.let(::get)
    }

    /** The catalogue indices of the given ids; unknown ids are ignored. */
    fun indexSet(ids: Collection<String>): BitSet = BitSet(size).apply {
        for (id in ids) indexOf(id).let { if (it >= 0) set(it) }
    }

    private fun textStart(index: Int) = if (index == 0) 0 else textEnds[index - 1]

    private fun tagStart(index: Int) = if (index == 0) 0 else tagEnds[index - 1]

    private fun hasId(index: Int, id: String, ignoreCase: Boolean): Boolean {
        val start = textStart(index)
        if (start + id.length >= textEnds[index]) return false
        for (i in id.indices) {
            if (!text[start + i].toInt().toChar().equals(id[i], ignoreCase)) return false
        }
        return text[start + id.length] == SEPARATOR
    }

    private fun hash(id: String): Int {
        var hash = 17
        for (char in id) hash = hash * 31 + char.code
        return spread(hash)
    }

    private fun hashOfId(index: Int): Int {
        var hash = 17
        var position = textStart(index)
        while (text[position] != SEPARATOR) hash = hash * 31 + text[position++]
        return spread(hash)
    }

    private fun spread(hash: Int): Int = (hash xor (hash ushr 15)) and (idTable.size - 1)

    class Builder(expectedSize: Int = 100_000) {
        private val text = ByteArrayBuilder(expectedSize * 90)
        private val textEnds = IntArrayBuilder(expectedSize)
        private val ratings = IntArrayBuilder(expectedSize)
        private val popularities = ByteArrayBuilder(expectedSize)
        private val tagIds = LinkedHashMap<String, Int>()
        private val tags = ByteArrayBuilder(expectedSize * 6)
        private val tagEnds = IntArrayBuilder(expectedSize)

        fun add(id: String, fen: String, moves: List<String>, rating: Int, popularity: Int, themes: List<String>) {
            text.add(id).add(SEPARATOR).add(fen).add(SEPARATOR)
            moves.forEachIndexed { i, move ->
                if (i > 0) text.add(' '.code.toByte())
                text.add(move)
            }
            textEnds.add(text.size)
            ratings.add(rating)
            popularities.add(popularity.coerceIn(-128, 127).toByte())
            for (theme in themes) {
                val tag = tagIds.getOrPut(theme) { tagIds.size }
                check(tag < 256) { "Too many different puzzle tags" }
                tags.add(tag.toByte())
            }
            tagEnds.add(tags.size)
        }

        fun build() = PuzzleCatalog(
            text = text.toArray(),
            textEnds = textEnds.toArray(),
            ratings = ratings.toArray().let { all -> ShortArray(all.size) { all[it].toShort() } },
            popularities = popularities.toArray(),
            tagNames = tagIds.keys.toTypedArray(),
            tags = tags.toArray(),
            tagEnds = tagEnds.toArray(),
        )
    }

    private companion object {
        const val SEPARATOR = '\n'.code.toByte()
    }
}

private class IntArrayBuilder(capacity: Int = 256) {
    private var values = IntArray(capacity)
    private var size = 0

    fun add(value: Int) {
        if (size == values.size) values = values.copyOf(size * 2)
        values[size++] = value
    }

    fun toArray(): IntArray = values.copyOf(size)
}

private class ByteArrayBuilder(capacity: Int) {
    private var values = ByteArray(capacity)
    var size = 0
        private set

    fun add(value: Byte): ByteArrayBuilder {
        if (size == values.size) values = values.copyOf(size * 2)
        values[size++] = value
        return this
    }

    fun add(value: String): ByteArrayBuilder {
        for (char in value) add(char.code.toByte())
        return this
    }

    fun toArray(): ByteArray = values.copyOf(size)
}
