package com.sebastianstrus.chesshub.data.puzzles

import java.io.IOException
import java.io.InputStream

/**
 * Reads `puzzles.json` as a stream, directly into a [PuzzleCatalog].
 *
 * The file is the one the iOS app uses: an array of objects with the fields id, fen, moves, rating,
 * popularity and themes. Reading its 24 MB with a general-purpose JSON library takes seconds and
 * creates millions of temporary objects; this reader handles plain JSON in one pass.
 */
class PuzzleParser private constructor(private val input: InputStream) {
    private val buffer = ByteArray(64 * 1024)
    private var position = 0
    private var limit = 0

    private var characters = CharArray(256)

    /** Moves and themes repeat all the time, so equal strings are created only once. */
    private val strings = arrayOfNulls<String>(4096)

    private fun parse(): PuzzleCatalog {
        val builder = PuzzleCatalog.Builder()
        expect('[')
        if (peekToken() == ']') return builder.build()
        do {
            readPuzzle(builder)
        } while (nextInList(']'))
        return builder.build()
    }

    private fun readPuzzle(builder: PuzzleCatalog.Builder) {
        var id = ""
        var fen = ""
        var moves = emptyList<String>()
        var rating = 0
        var popularity = 0
        var themes = emptyList<String>()
        expect('{')
        do {
            val name = readString()
            expect(':')
            when (name) {
                "id" -> id = readString()
                "fen" -> fen = readString()
                "moves" -> moves = readStrings()
                "rating" -> rating = readNumber()
                "popularity" -> popularity = readNumber()
                "themes" -> themes = readStrings()
                else -> skipValue()
            }
        } while (nextInList('}'))
        if (id.isNotEmpty() && moves.size >= 2) builder.add(id, fen, moves, rating, popularity, themes)
    }

    private fun readStrings(): List<String> {
        expect('[')
        if (peekToken() == ']') {
            position++
            return emptyList()
        }
        val result = ArrayList<String>(8)
        do result.add(readString()) while (nextInList(']'))
        return result
    }

    private fun readString(): String {
        expect('"')
        var length = 0
        var hash = 0
        while (true) {
            val char = when (val byte = read()) {
                '"'.code -> break
                '\\'.code -> readEscape()
                else -> byte.toChar()      // the file is plain ASCII
            }
            if (length == characters.size) characters = characters.copyOf(length * 2)
            characters[length++] = char
            hash = hash * 31 + char.code
        }
        val slot = (hash xor (hash ushr 12)) and (strings.size - 1)
        val known = strings[slot]
        if (known != null && known.length == length && known.indices.all { known[it] == characters[it] }) return known
        return String(characters, 0, length).also { strings[slot] = it }
    }

    private fun readEscape(): Char = when (val code = read()) {
        'n'.code -> '\n'
        't'.code -> '\t'
        'r'.code -> '\r'
        'b'.code -> '\b'
        'f'.code -> '\u000C'
        'u'.code -> (0 until 4).fold(0) { value, _ -> value * 16 + Character.digit(read(), 16) }.toChar()
        else -> code.toChar()
    }

    private fun readNumber(): Int {
        var char = peekToken()
        val negative = char == '-'
        if (negative) position++
        var value = 0
        var isFraction = false
        while (true) {
            char = peek()
            when (char) {
                in '0'..'9' -> if (!isFraction) value = value * 10 + (char - '0')
                '.' -> isFraction = true
                else -> break
            }
            position++
        }
        return if (negative) -value else value
    }

    private fun skipValue() {
        when (peekToken()) {
            '"' -> readString()
            '[', '{' -> {
                var depth = 0
                do {
                    when (peekToken()) {
                        '"' -> { readString(); continue }
                        '[', '{' -> depth++
                        ']', '}' -> depth--
                    }
                    position++
                } while (depth > 0)
            }
            else -> while (peek() !in ",]} \n\r\t") position++
        }
    }

    /** After a list item: true when a comma follows, false when the list ends with [end]. */
    private fun nextInList(end: Char): Boolean {
        val char = peekToken()
        if (char != ',' && char != end) throw IOException("Expected ',' or '$end' but found '$char'")
        position++
        return char == ','
    }

    private fun expect(char: Char) {
        val found = peekToken()
        if (found != char) throw IOException("Expected '$char' but found '$found'")
        position++
    }

    private fun peekToken(): Char {
        while (true) {
            val char = peek()
            if (char > ' ') return char
            position++
        }
    }

    private fun peek(): Char {
        if (position == limit) refill()
        return (buffer[position].toInt() and 0xFF).toChar()
    }

    private fun read(): Int {
        if (position == limit) refill()
        return buffer[position++].toInt() and 0xFF
    }

    private fun refill() {
        limit = input.read(buffer)
        position = 0
        if (limit <= 0) throw IOException("Unexpected end of the puzzle file")
    }

    companion object {
        @Throws(IOException::class)
        fun parse(input: InputStream): PuzzleCatalog = PuzzleParser(input).parse()
    }
}
