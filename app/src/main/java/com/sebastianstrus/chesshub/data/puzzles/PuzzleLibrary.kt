package com.sebastianstrus.chesshub.data.puzzles

import androidx.compose.runtime.Immutable
import com.sebastianstrus.chesshub.data.progress.UserProgress
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.BitSet
import kotlin.math.abs
import kotlin.random.Random

/** A list that creates its puzzles on demand, because a category can have tens of thousands of them. */
@Immutable
class PuzzleList(private val catalog: PuzzleCatalog, private val indices: IntArray) : AbstractList<Puzzle>(), RandomAccess {
    override val size: Int get() = indices.size

    override fun get(index: Int): Puzzle = catalog[indices[index]]

    fun id(index: Int): String = catalog.id(indices[index])

    override fun equals(other: Any?): Boolean =
        this === other || other is PuzzleList && catalog === other.catalog && indices.contentEquals(other.indices)

    override fun hashCode(): Int = indices.contentHashCode()
}

/** All puzzles together with what the player has done with them, at one moment. */
@Immutable
class PuzzleLibrary(val catalog: PuzzleCatalog, val progress: UserProgress) {

    private val solved: BitSet by lazy { catalog.indexSet(progress.solvedIds) }
    private val favorites: BitSet by lazy { catalog.indexSet(progress.favoriteIds) }

    private val solvedByTheme: Map<PuzzleTheme, Int> by lazy {
        buildMap {
            solved.forEachIndex { index -> catalog.forEachTheme(index) { merge(it, 1, Int::plus) } }
            put(PuzzleTheme.FAVORITES, solved.stream().filter(favorites::get).count().toInt())
        }
    }

    val size: Int get() = catalog.size

    /** The puzzle of the day, once it has been chosen. */
    val daily: Puzzle? get() = progress.daily?.let { puzzle(it.puzzleId) }

    /** The latest solved puzzles, most recent first. */
    val recentlySolved: List<Puzzle> by lazy { progress.recentlySolvedIds.take(RECENT_SHOWN).mapNotNull(::puzzle) }

    fun puzzle(id: String): Puzzle? = catalog.indexOf(id).let { if (it >= 0) catalog[it] else null }

    fun totalCount(theme: PuzzleTheme): Int =
        if (theme == PuzzleTheme.FAVORITES) progress.favoriteIds.size else catalog.indices(theme).size

    fun solvedCount(theme: PuzzleTheme): Int = solvedByTheme[theme] ?: 0

    /** The puzzles of a category that match [filter], in the order of the database. */
    fun puzzles(theme: PuzzleTheme, filter: PuzzleFilter = PuzzleFilter()): PuzzleList =
        PuzzleList(catalog, select(theme, filter))

    /**
     * The puzzle to continue with after [current]: the next unsolved one of the category, or the
     * first unsolved one when there are none left after it. Null when everything is solved.
     */
    fun nextPuzzle(current: Puzzle, theme: PuzzleTheme, filter: PuzzleFilter): Puzzle? {
        val position = catalog.indexOf(current.id)
        val unsolved = select(theme, filter).filter { !solved[it] && it != position }
        return (unsolved.firstOrNull { it > position } ?: unsolved.firstOrNull())?.let(catalog::get)
    }

    /** A random puzzle the player has not solved yet, or any puzzle when all are solved. */
    fun randomPuzzle(random: Random = Random): Puzzle? {
        if (size == 0) return null
        val unsolved = size - solved.cardinality()
        return if (unsolved == 0) catalog[random.nextInt(size)] else catalog[unsolvedAt(random.nextInt(unsolved))]
    }

    /** The puzzle for [date]: the same one all day long, and preferably one that is still unsolved. */
    fun dailyPuzzle(date: LocalDate): Puzzle? {
        if (size == 0) return null
        val day = abs(ChronoUnit.DAYS.between(DAILY_REFERENCE, date)).toInt()
        val unsolved = size - solved.cardinality()
        return if (unsolved == 0) catalog[day % size] else catalog[unsolvedAt(day % unsolved)]
    }

    /** Catalogue index of the [position]th unsolved puzzle. */
    private fun unsolvedAt(position: Int): Int {
        var index = solved.nextClearBit(0)
        repeat(position) { index = solved.nextClearBit(index + 1) }
        return index
    }

    private fun select(theme: PuzzleTheme, filter: PuzzleFilter): IntArray {
        val all = if (theme == PuzzleTheme.FAVORITES) favorites.stream().toArray() else catalog.indices(theme)
        if (filter == PuzzleFilter()) return all
        return all.filter { index ->
            catalog.rating(index) in filter.rating && when (filter.solved) {
                SolvedFilter.ALL -> true
                SolvedFilter.SOLVED -> solved[index]
                SolvedFilter.UNSOLVED -> !solved[index]
            }
        }.toIntArray()
    }

    private inline fun BitSet.forEachIndex(action: (Int) -> Unit) {
        var index = nextSetBit(0)
        while (index >= 0) {
            action(index)
            index = nextSetBit(index + 1)
        }
    }

    private companion object {
        const val RECENT_SHOWN = 20
        val DAILY_REFERENCE: LocalDate = LocalDate.of(2024, 1, 1)
    }
}
