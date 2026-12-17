package com.sebastianstrus.chesshub.ui.ar

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat.Type.statusBars
import androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.data.settings.AppSettings
import com.sebastianstrus.chesshub.di.LocalAppContainer
import com.sebastianstrus.chesshub.ui.ar.render.BoardSurface
import com.sebastianstrus.chesshub.ui.ar.scene.BoardHit
import com.sebastianstrus.chesshub.ui.components.BackButton
import com.sebastianstrus.chesshub.ui.components.GlassButton
import com.sebastianstrus.chesshub.ui.components.HubAlert
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.LocalIsWideWindow
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.TopBar
import com.sebastianstrus.chesshub.ui.components.TopBarTitle
import com.sebastianstrus.chesshub.ui.components.clearGlass
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.openAppSettings
import com.sebastianstrus.chesshub.ui.solver.SolverPhase
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.springOf
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull

/**
 * Puzzles on a 3D board that stands in the player's own room, or, on devices that cannot do that,
 * in a room on the screen.
 *
 * @param puzzleId the first puzzle, or null for a random one.
 * @param onPuzzleChanged called with the id of every following puzzle.
 */
@Composable
fun AugmentedRealityScreen(
    puzzleId: String?,
    theme: PuzzleTheme?,
    onPuzzleChanged: (String) -> Unit,
    onBack: () -> Unit,
) {
    val viewModel = hubViewModel { savedState ->
        AugmentedRealityViewModel(puzzleId, theme, puzzles, progress, settings, savedState, feedback)
    }
    val access = rememberArAccess() ?: return
    val settings by LocalAppContainer.current.settings.settings.collectAsStateWithLifecycle()

    HideStatusBar()
    val onNextPuzzle by rememberUpdatedState(onPuzzleChanged)
    LaunchedEffect(viewModel) {
        snapshotFlow { viewModel.puzzle?.id }.filterNotNull().drop(1).collect { onNextPuzzle(it) }
    }

    Box(Modifier.fillMaxSize().background(HubColors.Background)) {
        val place = access.place
        if (place != null) {
            BoardScreen(viewModel, place, settings, access::showRoom, onBack)
        } else {
            if (access.isCameraDenied) CameraDenied(onUseRoom = access::showRoom)
            ArTopBar(viewModel, settings, onBack)
        }
    }
}

/** What is known about the place the board stands in. */
private class PlaceState {
    var isSurfaceFound by mutableStateOf(false)
    var isTracking by mutableStateOf(false)

    /** The player has found out how to move the board. */
    var hasMovedBoard by mutableStateOf(false)
}

@Composable
private fun BoardScreen(
    viewModel: AugmentedRealityViewModel,
    place: ArPlace,
    settings: AppSettings,
    onCameraLost: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val placeState = remember(place) { PlaceState() }
    val surface = remember(place) {
        val session = (place as? ArPlace.World)?.session
        BoardSurface(context, session, object : BoardSurface.Listener {
            override fun onReady() {
                if (session == null) viewModel.placeBoard()
            }
            override fun onSurfaceFound() { placeState.isSurfaceFound = true }
            override fun onBoardPlaced() = viewModel.placeBoard()
            override fun onTrackingChanged(isTracking: Boolean) { placeState.isTracking = isTracking }
            override fun onTouched(hit: BoardHit) = viewModel.touch(hit)
            override fun onCameraLost() = onCameraLost()
        })
    }
    val cord = remember(viewModel) { PullCordState(onPull = viewModel::toggleLamp) }

    LaunchedEffect(surface) { viewModel.snapshots.collect(surface::show) }
    LifecycleResumeEffect(surface) {
        surface.onResume()
        onPauseOrDispose { surface.onPause() }
    }

    Box(
        Modifier.fillMaxSize().boardGestures(
            surface,
            cord,
            LocalLayoutDirection.current,
            onBoardMoved = { placeState.hasMovedBoard = true },
        ),
    ) {
        AndroidView(factory = { surface }, modifier = Modifier.fillMaxSize(), onRelease = BoardSurface::release)
        MistakeFlash(viewModel.board.mistakes)
        PullCord(cord, settings.arLightsOn, onClick = viewModel::toggleLamp, Modifier.fillMaxSize())
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        ArTopBar(viewModel, settings, onBack)
        Instructions(viewModel, isInWorld = place is ArPlace.World, placeState)
        Spacer(Modifier.weight(1f))
        Results(viewModel)
    }
}

/** The whole picture turns red for a moment after a wrong move. */
@Composable
private fun MistakeFlash(mistakes: Int) {
    val opacity = remember { Animatable(0f) }
    val before = remember { mistakes }
    LaunchedEffect(mistakes) {
        if (mistakes == before) return@LaunchedEffect
        opacity.animateTo(0.18f, tween(80))
        opacity.animateTo(0f, tween(400))
    }
    Spacer(Modifier.fillMaxSize().drawBehind { drawRect(HubColors.Danger, alpha = opacity.value) })
}

// region Top bar

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArTopBar(viewModel: AugmentedRealityViewModel, settings: AppSettings, onBack: () -> Unit) {
    TopBar(
        // The status bar is hidden, but the buttons keep their place.
        windowInsets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout),
        start = {
            BackButton(onBack, isClear = true)
            HintButton(viewModel)
        },
        end = {
            PiecesButton(settings.arFlatPieces, viewModel::toggleFlatPieces)
            // Room for the cord.
            Spacer(Modifier.size(if (LocalIsWideWindow.current) 12.dp else 4.dp))
        },
        title = { viewModel.puzzle?.let { TopBarTitle(stringResource(R.string.puzzle_number, it.id)) } },
    )
}

@Composable
private fun HintButton(viewModel: AugmentedRealityViewModel) {
    val isOn = viewModel.board.isHintVisible
    val isAvailable = viewModel.isPlaced && viewModel.board.session?.isSolved == false
    GlassButton(
        icon = if (isOn) R.drawable.ic_lightbulb else R.drawable.ic_lightbulb_outline,
        contentDescription = stringResource(R.string.action_hint),
        onClick = viewModel::showHint,
        tint = when {
            isOn -> HubColors.Gold
            isAvailable -> HubColors.TextPrimary
            else -> HubColors.TextPrimary.copy(alpha = 0.6f)
        },
        iconSize = 24.dp,
        enabled = isAvailable && !isOn,
        isClear = true,
    )
}

/** Changes between the 3D models and the flat pieces of the normal board. */
@Composable
private fun PiecesButton(isFlat: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clearGlass(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (isFlat) "3D" else "2D", color = HubColors.Gold, style = HubType.sans(17, HubType.Bold))
    }
}

@Composable
private fun HideStatusBar() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(statusBars())
        onDispose { bars.show(statusBars()) }
    }
}

// endregion

// region Messages

/** The steps that lead to the first move, one after the other. Each can be closed on its own. */
private enum class Instruction { SCAN, PLACE, MOVE_BOARD, PLAY }

@Composable
private fun Instructions(viewModel: AugmentedRealityViewModel, isInWorld: Boolean, placeState: PlaceState) {
    val puzzle = viewModel.puzzle ?: return
    var dismissed by remember(puzzle.id) { mutableStateOf(emptySet<Instruction>()) }
    val instruction = when {
        isInWorld && !placeState.isSurfaceFound -> Instruction.SCAN
        isInWorld && !viewModel.isPlaced -> Instruction.PLACE
        isInWorld && !placeState.isTracking -> Instruction.SCAN
        viewModel.phase != SolverPhase.PLAYING -> null
        !isInWorld && !placeState.hasMovedBoard && Instruction.MOVE_BOARD !in dismissed -> Instruction.MOVE_BOARD
        else -> Instruction.PLAY
    }.takeIf { it !in dismissed }

    AnimatedContent(
        instruction,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.md),
        transitionSpec = {
            (slideInVertically { -it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) using
                SizeTransform(clip = false)
        },
        contentAlignment = Alignment.TopCenter,
        label = "instruction",
    ) { current ->
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (current == null) return@Box
            InstructionBanner(
                icon = if (current == Instruction.SCAN) R.drawable.ic_scope else R.drawable.ic_tap,
                message = stringResource(
                    when (current) {
                        Instruction.SCAN -> R.string.ar_instruction_scan
                        Instruction.PLACE -> R.string.ar_instruction_place
                        Instruction.MOVE_BOARD -> R.string.ar_viewer_hint
                        Instruction.PLAY ->
                            if (puzzle.playerColor == PieceColor.WHITE) R.string.ar_white_to_move else R.string.ar_black_to_move
                    },
                ),
                detail = if (current == Instruction.PLAY) {
                    pluralStringResource(R.plurals.solver_find_moves, puzzle.playerMoveCount, puzzle.playerMoveCount)
                } else {
                    null
                },
                onDismiss = { dismissed = dismissed + current },
                // The cord hangs next to it.
                modifier = Modifier.padding(horizontal = Spacing.xxl),
            )
        }
    }
}

@Composable
private fun Results(viewModel: AugmentedRealityViewModel) {
    AnimatedContent(
        viewModel.phase,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = {
            (slideInVertically(springOf(0.4f, 0.8f)) { it } + fadeIn()) togetherWith
                (slideOutVertically { it } + fadeOut()) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.BottomCenter,
        label = "result",
    ) { phase ->
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.md + LocalTabBarSpace.current.bottom),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (phase != SolverPhase.PLAYING) ArResultBanner(viewModel, phase)
        }
    }
}

/** Nothing works without the camera, except the room on the screen. */
@Composable
private fun CameraDenied(onUseRoom: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically),
    ) {
        HubIcon(R.drawable.ic_camera, 52.dp, HubColors.TextSecondary)
        Text(
            stringResource(R.string.ar_camera_denied_title),
            color = HubColors.TextPrimary,
            style = HubType.sans(17, HubType.SemiBold),
        )
    }
    var isAsking by remember { mutableStateOf(true) }
    if (isAsking) {
        HubAlert(
            title = stringResource(R.string.ar_camera_denied_title),
            text = stringResource(R.string.ar_camera_denied_body),
            confirmLabel = stringResource(R.string.settings_open_settings),
            onConfirm = context::openAppSettings,
            dismissLabel = stringResource(R.string.ar_use_3d_board),
            onDismiss = onUseRoom,
        )
    }
}

// endregion
