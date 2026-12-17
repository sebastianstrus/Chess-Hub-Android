package com.sebastianstrus.chesshub.data.puzzles

import java.io.File

/** The database that ships with the app, read once for all tests. */
object PuzzleDatabase {
    val file = File("src/main/assets/puzzles.json")
    val catalog: PuzzleCatalog by lazy { file.inputStream().use(PuzzleParser::parse) }
}
