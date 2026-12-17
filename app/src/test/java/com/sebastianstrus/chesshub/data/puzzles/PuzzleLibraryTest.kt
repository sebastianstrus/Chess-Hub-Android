package com.sebastianstrus.chesshub.data.puzzles

import com.sebastianstrus.chesshub.data.progress.UserProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class PuzzleLibraryTest {
    private val all = List(PuzzleDatabase.catalog.size) { PuzzleDatabase.catalog[it] }

    private fun library(solved: Collection<String> = emptySet(), favorites: Collection<String> = emptySet()) =
        PuzzleLibrary(PuzzleDatabase.catalog, UserProgress(solvedIds = solved.toSet(), favoriteIds = favorites.toSet()))

    private fun belongsTo(puzzle: Puzzle, theme: PuzzleTheme): Boolean {
        val isOther = puzzle.themes.none { it in PuzzleTheme.specificKeys }
        return when (theme) {
            PuzzleTheme.OTHER_ENDGAME -> isOther && "endgame" in puzzle.themes
            PuzzleTheme.OTHER_MIDDLEGAME -> isOther && "middlegame" in puzzle.themes
            else -> theme.key in puzzle.themes
        }
    }

    @Test
    fun `every category contains the right puzzles`() {
        val library = library()
        for (theme in PuzzleTheme.browsable) {
            val expected = all.filter { belongsTo(it, theme) }
            assertEquals(theme.name, expected, library.puzzles(theme).toList())
            assertEquals(theme.name, expected.size, library.totalCount(theme))
            assertTrue("$theme is empty", expected.isNotEmpty())
        }
    }

    @Test
    fun `filters by rating and by what is solved`() {
        val forks = library().puzzles(PuzzleTheme.FORK)
        val solved = forks.filterIndexed { index, _ -> index % 3 == 0 }.map { it.id }
        val library = library(solved)
        assertEquals(solved.size, library.solvedCount(PuzzleTheme.FORK))
        assertEquals(solved, library.puzzles(PuzzleTheme.FORK, PuzzleFilter(solved = SolvedFilter.SOLVED)).map { it.id })
        assertEquals(
            forks.size - solved.size,
            library.puzzles(PuzzleTheme.FORK, PuzzleFilter(solved = SolvedFilter.UNSOLVED)).size,
        )
        val advanced = library.puzzles(PuzzleTheme.FORK, PuzzleFilter(rating = RatingRange.ADVANCED))
        assertEquals(forks.filter { it.rating in 1600..2000 }, advanced.toList())
    }

    @Test
    fun `solved counts per category match the puzzles`() {
        val solved = all.shuffled(Random(1)).take(500)
        val library = library(solved.map { it.id }, favorites = solved.take(10).map { it.id } + all.first { it !in solved }.id)
        for (theme in PuzzleTheme.browsable) {
            assertEquals(theme.name, solved.count { belongsTo(it, theme) }, library.solvedCount(theme))
        }
        assertEquals(10, library.solvedCount(PuzzleTheme.FAVORITES))
        assertEquals(11, library.totalCount(PuzzleTheme.FAVORITES))
    }

    @Test
    fun `favourites are listed in the order of the database`() {
        val favorites = listOf(all[500], all[3], all[99_999])
        val library = library(favorites = favorites.map { it.id } + "unknown")
        assertEquals(listOf(all[3], all[500], all[99_999]), library.puzzles(PuzzleTheme.FAVORITES).toList())
    }

    @Test
    fun `next puzzle is the next unsolved one and wraps around`() {
        val pins = library().puzzles(PuzzleTheme.PIN)
        val none = PuzzleFilter()
        assertEquals(pins[1], library(listOf(pins[0].id)).nextPuzzle(pins[0], PuzzleTheme.PIN, none))
        assertEquals(pins[3], library(listOf(pins[1].id, pins[2].id)).nextPuzzle(pins[1], PuzzleTheme.PIN, none))
        assertEquals(pins[0], library(listOf(pins.last().id)).nextPuzzle(pins.last(), PuzzleTheme.PIN, none))
        assertNull(library(pins.map { it.id }).nextPuzzle(pins[4], PuzzleTheme.PIN, none))
        // The puzzle just solved has left the list, but the player still continues from where they were.
        assertEquals(
            pins[6],
            library(listOf(pins[5].id)).nextPuzzle(pins[5], PuzzleTheme.PIN, PuzzleFilter(solved = SolvedFilter.UNSOLVED)),
        )
    }

    @Test
    fun `puzzles can be found by what the user types`() {
        val puzzle = all[777]
        assertEquals(puzzle, PuzzleDatabase.catalog.search(" ${puzzle.id} "))
        val lowercase = puzzle.id.lowercase()
        assertTrue(PuzzleDatabase.catalog.search(lowercase)!!.id.equals(puzzle.id, ignoreCase = true))
        for (input in listOf("", "  ", "no such puzzle", "ąęś", "x".repeat(500))) assertNull(PuzzleDatabase.catalog.search(input))
    }

    @Test
    fun `puzzle of the day is stable, changes daily and skips solved ones`() {
        val today = LocalDate.of(2026, 12, 16)
        val days = 1080      // from 1 January 2024
        val daily = library().dailyPuzzle(today)!!
        assertEquals(all[days], daily)
        assertEquals(daily, library().dailyPuzzle(today))
        assertNotEquals(daily, library().dailyPuzzle(today.plusDays(1)))
        assertEquals(all[days + 1], library(listOf(all[5].id)).dailyPuzzle(today))
        assertEquals(daily, library(all.map { it.id }).dailyPuzzle(today))
    }

    @Test
    fun `random puzzle is one that is not solved yet`() {
        val unsolved = all[4321]
        assertEquals(unsolved, library(all.map { it.id } - unsolved.id).randomPuzzle())
        assertTrue(library(all.map { it.id }).randomPuzzle() in all)
    }
}
