package com.sebastianstrus.chesshub.ui.board

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.zIndex
import com.sebastianstrus.chesshub.chess.Move
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Position
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.settings.BoardTheme
import com.sebastianstrus.chesshub.game.BoardPiece
import com.sebastianstrus.chesshub.ui.components.softShadow
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.springOf
import kotlin.math.roundToInt

/** The board on which puzzles are solved, by tapping or dragging pieces. It always reads from left to right. */
@Composable
fun ChessBoard(state: BoardState, modifier: Modifier = Modifier) {
    val session = state.session ?: return Spacer(modifier.aspectRatio(1f).background(HubColors.SurfaceElevated))
    val isFlipped = session.playerColor == PieceColor.BLACK

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.aspectRatio(1f).clipToBounds().systemGestureExclusion()) {
            val geometry = BoardGeometry(constraints.maxWidth / 8f, isFlipped)
            val drag = remember(state.boardId, geometry) { DragState() }

            Box(Modifier.fillMaxSize().boardGestures(state, drag, geometry)) {
                SquareLayer(state, geometry)
                key(state.boardId) {
                    state.lastCapture?.let { captured -> key(captured.id) { CapturedPiece(captured, geometry) } }
                    for (piece in session.pieces) {
                        key(piece.id) {
                            AnimatedPiece(
                                piece = piece,
                                geometry = geometry,
                                isAnimated = state.isLastMoveAnimated,
                                isOnTop = piece.square == session.lastMove?.to,
                                isDragged = drag.from == piece.square,
                            )
                        }
                    }
                }
                drag.from?.let { from -> session.pieceAt(from)?.let { DraggedPiece(it, drag, geometry) } }
                MistakeFlash(state)
                if (state.promotion == null) SpokenSquares(state, geometry)
            }
            PromotionPicker(state, geometry)
        }
    }
}

/**
 * How large a board can be with something as high as [above] on top of it, so that all of it is
 * visible without scrolling. In very small windows it would be tiny, so there it is cut off after all.
 */
@Composable
fun BoxWithConstraintsScope.boardSizeBelow(above: Dp): Dp {
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return (maxHeight - above - navigationBar).coerceIn(maxWidth * 0.7f, maxWidth)
}

// region Gestures

private class DragState {
    var from by mutableStateOf<Square?>(null)
    var position by mutableStateOf(Offset.Zero)
}

private fun Modifier.boardGestures(state: BoardState, drag: DragState, geometry: BoardGeometry): Modifier =
    pointerInput(state, drag, geometry) {
        val threshold = 4.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown()
            val origin = geometry.squareAt(down.position)
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.find { it.id == down.id } ?: break
                    if (!change.pressed) {
                        when {
                            // Cancelled, for example because the system has taken the drag for the back gesture.
                            change.isConsumed -> Unit
                            drag.from == null -> state.tap(origin)
                            else -> state.drop(origin, geometry.squareAt(change.position))
                        }
                        change.consume()
                        break
                    }
                    if (drag.from == null && (change.position - down.position).getDistance() > threshold) {
                        // Anything but a movable piece leaves the gesture to the scrolling page.
                        if (change.isConsumed || !state.pickUp(origin)) break
                        drag.from = origin
                    }
                    if (drag.from != null) {
                        drag.position = change.position
                        change.consume()
                    }
                }
            } finally {
                drag.from = null
            }
        }
    }

// endregion

// region Squares

@Composable
private fun SquareLayer(state: BoardState, geometry: BoardGeometry) {
    val theme = LocalBoardStyle.current.theme
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val labelStyle = with(LocalDensity.current) {
        HubType.sans(10, HubType.Bold).copy(fontSize = (geometry.squareSize * 0.2f).toSp())
    }
    val session = state.session ?: return
    val check = rememberCheckGlow(session.position)
    val hint = state.hint
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            drawSquares(theme)
            drawHighlights(state.selected, session.lastMove, geometry)
            drawLabels(measurer, labelStyle, theme, geometry)
            check.square?.let { drawCheckGlow(geometry.center(it), geometry.squareSize, check.strength()) }
        },
    )
    if (hint != null) HintGlow(geometry, hint)
    Spacer(Modifier.fillMaxSize().drawBehind { drawTargets(state.targets, session.position, geometry) })
}

private fun DrawScope.drawHighlights(selected: Square?, lastMove: Move?, geometry: BoardGeometry) {
    val square = Size(geometry.squareSize, geometry.squareSize)
    for (moved in listOfNotNull(lastMove?.from, lastMove?.to)) {
        drawRect(if (moved.isLight) LastMoveLight else LastMoveDark, geometry.topLeft(moved), square)
    }
    if (selected != null) {
        drawRect(if (selected.isLight) SelectedLight else SelectedDark, geometry.topLeft(selected), square)
    }
}

private fun DrawScope.drawLabels(measurer: TextMeasurer, style: TextStyle, theme: BoardTheme, geometry: BoardGeometry) {
    fun drawLabel(text: String, square: Square, x: Float, y: Float) {
        // Every label has the colour of the other squares.
        val color = Color(if (square.isLight) theme.darkSquare else theme.lightSquare).copy(alpha = 0.6f)
        val layout = measurer.measure(text, style)
        val center = geometry.topLeft(square) + Offset(x, y) * geometry.squareSize
        drawText(layout, color, center - Offset(layout.size.width / 2f, layout.size.height / 2f))
    }
    for (i in 0..7) {
        drawLabel("${i + 1}", Square.of(if (geometry.isFlipped) 7 else 0, i), x = 0.15f, y = 0.18f)
        drawLabel("${'a' + i}", Square.of(i, if (geometry.isFlipped) 7 else 0), x = 0.85f, y = 0.82f)
    }
}

private fun DrawScope.drawTargets(targets: Set<Square>, position: Position, geometry: BoardGeometry) {
    val square = geometry.squareSize
    for (target in targets) {
        val center = geometry.center(target)
        if (position.pieceAt(target) != null) {
            val width = square * 0.1f
            drawCircle(HubColors.Gold.copy(alpha = 0.75f), (square * 0.92f - width) / 2, center, style = Stroke(width))
        } else {
            drawCircle(HubColors.Gold.copy(alpha = 0.45f), square * 0.15f, center)
        }
    }
}

private class CheckGlow(val square: Square?, val strength: () -> Float)

/** Keeps the square of the king while the glow fades out after the check is over. */
@Composable
private fun rememberCheckGlow(position: Position): CheckGlow {
    val king = position.checkedKing
    var lastKing by remember { mutableStateOf(king) }
    if (king != null) lastKing = king
    val strength = animateFloatAsState(if (king != null) 1f else 0f, tween(200, easing = HubEasing.InOut), label = "check")
    return CheckGlow(lastKing) { strength.value }
}

private fun DrawScope.drawCheckGlow(center: Offset, square: Float, strength: Float) {
    if (strength == 0f) return
    val radius = square * 0.72f
    val brush = Brush.radialGradient(
        0.05f / 0.72f to Color.Red.copy(alpha = 0.75f),
        0.39f / 0.72f to Color.Red.copy(alpha = 0.45f),
        1f to Color.Red.copy(alpha = 0f),
        center = center,
        radius = radius,
    )
    drawCircle(brush, radius, center, alpha = strength, blendMode = BlendMode.Multiply)
}

/** A pulsing light on the square of the piece to move. */
@Composable
private fun HintGlow(geometry: BoardGeometry, square: Square) {
    val pulse by rememberInfiniteTransition("hint").animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, easing = HubEasing.InOut), RepeatMode.Reverse),
        label = "pulse",
    )
    Spacer(
        Modifier.fillMaxSize().drawBehind {
            val size = geometry.squareSize
            val center = geometry.center(square)
            val glow = Brush.radialGradient(
                0.05f / 0.7f to HubColors.Gold.copy(alpha = 0.55f),
                0.375f / 0.7f to HubColors.Gold.copy(alpha = 0.3f),
                1f to HubColors.Gold.copy(alpha = 0f),
                center = center,
                radius = size * 0.7f,
            )
            drawCircle(glow, size * 0.7f, center, alpha = pulse, blendMode = BlendMode.Plus)
            val width = size * 0.06f
            val side = size * 0.92f - width
            drawRoundRect(
                color = HubColors.Gold.copy(alpha = 0.9f * pulse),
                topLeft = center - Offset(side / 2, side / 2),
                size = Size(side, side),
                cornerRadius = CornerRadius(size * 0.1f),
                style = Stroke(width),
            )
        },
    )
}

// endregion

// region Pieces

@Composable
private fun AnimatedPiece(
    piece: BoardPiece,
    geometry: BoardGeometry,
    isAnimated: Boolean,
    isOnTop: Boolean,
    isDragged: Boolean,
) {
    // Measured in squares, so nothing moves when the board changes its size.
    val target = Offset(geometry.column(piece.square).toFloat(), geometry.row(piece.square).toFloat())
    val position = remember { Animatable(target, Offset.VectorConverter) }
    LaunchedEffect(target) {
        if (isAnimated) position.animateTo(target, springOf(response = 0.25f, damping = 0.8f)) else position.snapTo(target)
    }
    PieceImage(
        piece = piece.piece,
        geometry = geometry,
        modifier = Modifier
            .zIndex(if (isOnTop) 1f else 0f)
            .offset { ((if (isAnimated) position.value else target) * geometry.squareSize).round() }
            .graphicsLayer { alpha = if (isDragged) 0.2f else 1f },
    )
}

@Composable
private fun CapturedPiece(piece: BoardPiece, geometry: BoardGeometry) {
    val opacity = remember { Animatable(1f) }
    LaunchedEffect(Unit) { opacity.animateTo(0f, tween(180)) }
    if (opacity.value > 0f) {
        PieceImage(
            piece = piece.piece,
            geometry = geometry,
            modifier = Modifier.offset { geometry.topLeft(piece.square).round() }.graphicsLayer { alpha = opacity.value },
        )
    }
}

@Composable
private fun DraggedPiece(piece: Piece, drag: DragState, geometry: BoardGeometry) {
    val shadow = with(LocalDensity.current) { PieceShadow(blur = 12.dp.toPx(), offset = 4.dp.toPx(), opacity = 0.5f) }
    val size = geometry.squareSize * 1.18f
    PieceImage(
        piece = piece,
        geometry = geometry,
        size = size.roundToInt(),
        shadow = shadow,
        modifier = Modifier.zIndex(2f).offset { (drag.position - Offset(size / 2, size / 2)).round() },
    )
}

@Composable
private fun PieceImage(
    piece: Piece,
    geometry: BoardGeometry,
    modifier: Modifier = Modifier,
    size: Int = geometry.squareSize.roundToInt(),
    shadow: PieceShadow? = with(LocalDensity.current) {
        PieceShadow(blur = 1.5.dp.toPx(), offset = 1.dp.toPx(), opacity = 0.3f)
    },
) {
    val set = LocalBoardStyle.current.pieces
    val images = LocalPieceImages.current
    val image = remember(set, piece, size, shadow) { images.get(set, piece, size, shadow) }
    val margin = shadow?.margin ?: 0
    Spacer(
        modifier
            .size(with(LocalDensity.current) { size.toDp() })
            .drawBehind { drawImage(image, dstOffset = IntOffset(-margin, -margin), dstSize = IntSize(image.width, image.height)) },
    )
}

@Composable
private fun MistakeFlash(state: BoardState) {
    val flash = remember { Animatable(0f) }
    val seen = remember { intArrayOf(state.mistakes) }
    LaunchedEffect(state.mistakes) {
        if (state.mistakes == seen[0]) return@LaunchedEffect
        seen[0] = state.mistakes
        flash.animateTo(1f, tween(80, easing = HubEasing.In))
        flash.animateTo(0f, tween(400, easing = HubEasing.Out))
    }
    Spacer(Modifier.fillMaxSize().zIndex(3f).drawBehind { drawRect(Color.Red.copy(alpha = 0.18f * flash.value)) })
}

// endregion

/**
 * What screen readers find on the board: a button for every square. The pieces are named by their
 * chess characters, which need no translation.
 */
@Composable
private fun SpokenSquares(state: BoardState, geometry: BoardGeometry) {
    val position = state.session?.position ?: return
    val size = with(LocalDensity.current) { geometry.squareSize.toDp() }
    Box(Modifier.fillMaxSize().semantics { isTraversalGroup = true }) {
        for (square in Square.all) {
            val piece = position.pieceAt(square)
            val isSelected = square == state.selected
            Spacer(
                Modifier
                    .offset(size * geometry.column(square), size * geometry.row(square))
                    .size(size)
                    .semantics {
                        contentDescription = if (piece == null) square.name else "${piece.figurine} ${square.name}"
                        selected = isSelected
                        onClick {
                            state.tap(square)
                            true
                        }
                    },
            )
        }
    }
}

@Composable
private fun PromotionPicker(state: BoardState, geometry: BoardGeometry) {
    // The last choice stays visible while the picker fades out.
    var pending by remember { mutableStateOf(state.promotion) }
    state.promotion?.let { pending = it }
    val color = state.session?.playerColor ?: return
    AnimatedVisibility(state.promotion != null, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        val promotion = pending ?: return@AnimatedVisibility
        val images = LocalPieceImages.current
        val set = LocalBoardStyle.current.pieces
        val noRipple = remember { MutableInteractionSource() }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(noRipple, indication = null, onClick = state::cancelPromotion),
        ) {
            val column = geometry.column(promotion.to)
            val row = geometry.row(promotion.to)
            val direction = if (row == 0) 1 else -1
            val square = with(LocalDensity.current) { geometry.squareSize.toDp() }
            Position.PROMOTIONS.forEachIndexed { index, kind: PieceKind ->
                val size = (geometry.squareSize * 0.78f).roundToInt()
                val place = Offset(column.toFloat(), (row + index * direction).toFloat()) * geometry.squareSize
                Box(
                    Modifier
                        .offset { place.round() }
                        .size(square)
                        .padding(square * 0.03f)
                        .softShadow(CircleShape, Color.Black.copy(alpha = 0.35f), softness = 4.dp, y = 2.dp)
                        .background(Color.White, CircleShape)
                        .clip(CircleShape)
                        .clickable { state.promote(kind) },
                    contentAlignment = Alignment.Center,
                ) {
                    val piece = Piece(color, kind)
                    Image(images.get(set, piece, size), contentDescription = piece.figurine.toString())
                }
            }
        }
    }
}

private val SelectedLight = Color(0xFFF6F669)
private val SelectedDark = Color(0xFFBBCC44)
private val LastMoveLight = Color(0xFFCDD16E)
private val LastMoveDark = Color(0xFFAAAA44)
