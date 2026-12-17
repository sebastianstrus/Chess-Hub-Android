package com.sebastianstrus.chesshub.ui.statistics

import androidx.lifecycle.ViewModel
import com.sebastianstrus.chesshub.data.DeviceClock
import com.sebastianstrus.chesshub.data.progress.Accuracy
import com.sebastianstrus.chesshub.data.progress.AccuracyRange
import com.sebastianstrus.chesshub.data.progress.ActivityBucket
import com.sebastianstrus.chesshub.data.progress.ActivityGranularity
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import com.sebastianstrus.chesshub.data.progress.UserProgress
import com.sebastianstrus.chesshub.data.puzzles.PuzzleLibrary
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import kotlinx.coroutines.flow.StateFlow
import java.time.temporal.WeekFields
import java.util.Locale

class StatisticsViewModel(
    puzzles: PuzzleRepository,
    private val progress: ProgressRepository,
    private val clock: DeviceClock,
) : ViewModel() {

    val library: StateFlow<PuzzleLibrary?> = puzzles.library

    fun activity(progress: UserProgress, granularity: ActivityGranularity, locale: Locale): List<ActivityBucket> =
        progress.activity(granularity, clock.today(), WeekFields.of(locale).firstDayOfWeek)

    fun accuracy(progress: UserProgress, range: AccuracyRange): Accuracy = progress.accuracy(range, clock.now())

    fun hintsUsed(progress: UserProgress, range: AccuracyRange): Int = progress.hintsUsed(range, clock.now())

    fun reset() = progress.reset()
}
