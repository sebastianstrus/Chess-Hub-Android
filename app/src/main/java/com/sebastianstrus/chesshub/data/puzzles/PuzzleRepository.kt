package com.sebastianstrus.chesshub.data.puzzles

import android.util.Log
import com.sebastianstrus.chesshub.data.DeviceClock
import com.sebastianstrus.chesshub.data.progress.DailyPuzzle
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStream

/** Access to the puzzle database and the filter of the puzzle lists. */
class PuzzleRepository(
    private val openDatabase: () -> InputStream,
    private val progress: ProgressRepository,
    private val clock: DeviceClock,
    private val scope: CoroutineScope,
) {
    private val catalog = MutableStateFlow<PuzzleCatalog?>(null)

    /** Null while the database is being read. */
    val library: StateFlow<PuzzleLibrary?> =
        combine(catalog, progress.progress) { catalog, progress -> catalog?.let { PuzzleLibrary(it, progress) } }
            .stateIn(scope, SharingStarted.Eagerly, null)

    private val currentFilter = MutableStateFlow(PuzzleFilter())
    val filter: StateFlow<PuzzleFilter> = currentFilter.asStateFlow()

    private var loading: Job? = null

    /** Starts reading the database; calling it again does nothing. */
    fun load() {
        if (loading != null) return
        loading = scope.launch(Dispatchers.Default) {
            catalog.value = try {
                openDatabase().use(PuzzleParser::parse)
            } catch (error: IOException) {
                Log.e("PuzzleRepository", "Cannot read the puzzle database", error)
                PuzzleCatalog.Builder(0).build()
            }
            progress.awaitLoaded()
            refreshDailyPuzzle()
        }
    }

    suspend fun awaitLibrary(): PuzzleLibrary = library.filterNotNull().first()

    fun setFilter(filter: PuzzleFilter) {
        currentFilter.value = filter
    }

    /** Chooses a new puzzle of the day when the day has changed. */
    fun refreshDailyPuzzle() {
        val catalog = catalog.value ?: return
        val today = clock.today()
        val current = progress.progress.value
        if (current.daily?.date == today.toString() && catalog.indexOf(current.daily.puzzleId) >= 0) return
        val puzzle = PuzzleLibrary(catalog, current).dailyPuzzle(today) ?: return
        progress.setDailyPuzzle(DailyPuzzle(date = today.toString(), puzzleId = puzzle.id))
    }
}
