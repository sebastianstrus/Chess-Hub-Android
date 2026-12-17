package com.sebastianstrus.chesshub.data.puzzles

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class PuzzleParserTest {

    @Serializable
    private data class JsonPuzzle(
        val id: String,
        val fen: String,
        val moves: List<String>,
        val rating: Int,
        val popularity: Int,
        val themes: List<String>,
    )

    @Test
    fun `reads the whole database exactly like a standard JSON parser`() {
        val expected = Json.decodeFromString<List<JsonPuzzle>>(PuzzleDatabase.file.readText())
        val catalog = PuzzleDatabase.catalog
        assertEquals(100_000, catalog.size)
        assertEquals(expected.size, catalog.size)
        expected.forEachIndexed { index, item ->
            assertEquals(Puzzle(item.id, item.fen, item.moves, item.rating, item.popularity, item.themes), catalog[index])
            assertEquals(index, catalog.indexOf(item.id))
        }
    }

    @Test
    fun `copes with white space, escapes, unknown fields and negative numbers`() {
        val json = """
            [ { "extra" : { "a" : [1, "]}", null] }, "id" : "aB\/c", "fen" : "8/8/8/8/8/8/8/8 w - - 0 1",
                "moves" : [ "e2e4" , "e7e5" ], "rating" : 1500, "popularity" : -12, "themes" : [ ], "more": -1.5e3 },
              {"id":"x","fen":"8/8/8/8/8/8/8/8 w - - 0 1","moves":["e2e4"],"rating":1,"popularity":1,"themes":[]} ]
        """
        val catalog = PuzzleParser.parse(json.byteInputStream())
        assertEquals("a puzzle without an answer is skipped", 1, catalog.size)
        assertEquals(Puzzle("aB/c", "8/8/8/8/8/8/8/8 w - - 0 1", listOf("e2e4", "e7e5"), 1500, -12, emptyList()), catalog[0])
        assertEquals(0, PuzzleParser.parse("[]".byteInputStream()).size)
    }

    @Test
    fun `reports a damaged file`() {
        for (json in listOf("", "{", "[{\"id\":\"x\"", "[{\"id\":1}]")) {
            assertThrows(json, IOException::class.java) { PuzzleParser.parse(json.byteInputStream()) }
        }
    }
}
