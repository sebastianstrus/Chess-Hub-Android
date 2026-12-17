package com.sebastianstrus.chesshub.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.ui.board.LocalBoardStyle
import com.sebastianstrus.chesshub.ui.board.PuzzleThumbnail
import com.sebastianstrus.chesshub.ui.board.drawable
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.RatingBadge
import com.sebastianstrus.chesshub.ui.components.WholeWords
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.growIn
import com.sebastianstrus.chesshub.ui.components.rememberEntrance
import com.sebastianstrus.chesshub.ui.puzzles.PuzzleCategory
import com.sebastianstrus.chesshub.ui.puzzles.style
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient
import com.sebastianstrus.chesshub.ui.theme.springOf

// region Quick challenge

@Composable
fun ArCard(onClick: () -> Unit) = ChallengeCard(
    tile = {
        IconTile(
            R.drawable.ic_ar,
            HubColors.Violet,
            diagonalGradient(HubColors.Violet.copy(alpha = 0.28f), HubColors.Sky.copy(alpha = 0.08f)),
            HubColors.Violet.copy(alpha = 0.45f),
        )
    },
    eyebrow = stringResource(R.string.home_ar_eyebrow),
    eyebrowColor = HubColors.Violet,
    eyebrowIcon = R.drawable.ic_cube,
    title = stringResource(R.string.home_ar_title),
    subtitle = stringResource(R.string.home_ar_subtitle),
    border = HubColors.Violet.copy(alpha = 0.3f),
    onClick = onClick,
)

@Composable
fun DailyPuzzleCard(puzzle: Puzzle, isSolved: Boolean, onClick: () -> Unit) = ChallengeCard(
    tile = {
        Box(
            Modifier
                .size(72.dp)
                .card(
                    color = HubColors.Surface,
                    border = if (isSolved) HubColors.Success.copy(alpha = 0.4f) else HubColors.Border,
                ),
            contentAlignment = Alignment.Center,
        ) {
            PuzzleThumbnail(puzzle, Modifier.size(56.dp).clip(RoundedCornerShape(4.dp)))
        }
    },
    eyebrow = stringResource(R.string.home_daily_eyebrow),
    eyebrowIcon = if (isSolved) R.drawable.ic_check_circle else null,
    eyebrowIconColor = HubColors.Success,
    title = stringResource(R.string.puzzle_number, puzzle.id),
    subtitle = if (isSolved) stringResource(R.string.home_daily_completed) else stringResource(R.string.puzzle_rating, puzzle.rating),
    subtitleColor = if (isSolved) HubColors.Success else HubColors.TextTertiary,
    badge = { if (!isSolved) RatingBadge(puzzle.rating) },
    onClick = onClick,
)

@Composable
fun PuzzleRushCard(onClick: () -> Unit) = ChallengeCard(
    tile = {
        IconTile(
            R.drawable.ic_bolt,
            HubColors.Gold,
            diagonalGradient(HubColors.Gold.copy(alpha = 0.2f), HubColors.Gold.copy(alpha = 0.05f)),
            HubColors.Gold.copy(alpha = 0.4f),
        )
    },
    eyebrow = stringResource(R.string.home_rush_eyebrow),
    eyebrowIcon = R.drawable.ic_flame,
    title = stringResource(R.string.home_rush_title),
    subtitle = stringResource(R.string.home_rush_subtitle),
    onClick = onClick,
)

@Composable
private fun IconTile(@DrawableRes icon: Int, tint: Color, background: Brush, border: Color) {
    Box(
        Modifier.size(72.dp).card(Radius.md, Color.Transparent, SolidColor(border)).background(background),
        contentAlignment = Alignment.Center,
    ) {
        HubIcon(icon, 44.dp, tint)
    }
}

@Composable
private fun ChallengeCard(
    tile: @Composable () -> Unit,
    eyebrow: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    eyebrowColor: Color = HubColors.Gold,
    @DrawableRes eyebrowIcon: Int? = null,
    eyebrowIconColor: Color = eyebrowColor,
    subtitleColor: Color = HubColors.TextTertiary,
    border: Color = HubColors.Gold.copy(alpha = 0.25f),
    badge: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .card(Radius.lg, border = border)
            .clickable(onClick = onClick)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tile()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                val style = HubType.sans(10, HubType.SemiBold, tracking = 1.5.sp)
                Text(
                    eyebrow,
                    modifier = Modifier.weight(1f, fill = false),
                    color = eyebrowColor,
                    autoSize = WholeWords(style.fontSize),
                    style = style,
                )
                if (eyebrowIcon != null) HubIcon(eyebrowIcon, 12.dp, eyebrowIconColor)
            }
            Text(title, color = HubColors.TextPrimary, style = HubType.sans(16, HubType.SemiBold))
            Text(subtitle, color = subtitleColor, style = HubType.sans(13))
        }
        badge()
        HubIcon(R.drawable.ic_chevron_forward, 16.dp, HubColors.TextTertiary)
    }
}

// endregion

// region Categories

private val decorations = listOf(
    Piece(PieceColor.WHITE, PieceKind.PAWN),
    Piece(PieceColor.WHITE, PieceKind.KNIGHT),
    Piece(PieceColor.WHITE, PieceKind.BISHOP),
    Piece(PieceColor.WHITE, PieceKind.ROOK),
    Piece(PieceColor.BLACK, PieceKind.KNIGHT),
    Piece(PieceColor.BLACK, PieceKind.KING),
    Piece(PieceColor.BLACK, PieceKind.QUEEN),
    Piece(PieceColor.BLACK, PieceKind.ROOK),
)

@Composable
fun CategoryCard(category: PuzzleCategory, index: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = category.theme.style
    val entrance = rememberEntrance(delayMillis = index % 4 * 70L, spec = springOf(0.5f, 0.75f))
    Box(
        modifier
            .heightIn(min = 130.dp)
            .growIn(entrance, from = 0.9f)
            .card(
                Radius.lg,
                HubColors.SurfaceElevated,
                diagonalGradient(style.color.copy(alpha = 0.4f), style.darkColor.copy(alpha = 0.1f)),
            )
            .background(diagonalGradient(style.color.copy(alpha = 0.15f), style.color.copy(alpha = 0f)))
            .clickable(onClick = onClick),
    ) {
        Image(
            painterResource(LocalBoardStyle.current.pieces.drawable(decorations[index % decorations.size])),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = 16.dp).size(56.dp).rotate(-10f),
            colorFilter = ColorFilter.tint(style.color.copy(alpha = 0.15f)),
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Box(
                Modifier.size(36.dp).background(style.gradient, RoundedCornerShape(Radius.sm)),
                contentAlignment = Alignment.Center,
            ) {
                HubIcon(style.icon, 21.dp, Color.White)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val font = HubType.sans(15, HubType.SemiBold)
                Text(
                    stringResource(style.title),
                    color = HubColors.TextPrimary,
                    autoSize = WholeWords(font.fontSize),
                    style = font,
                )
                Text(
                    pluralStringResource(R.plurals.puzzles_count, category.count, category.count),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(12),
                )
            }
        }
        if (category.isLocked) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.sm)
                    .card(100.dp, HubColors.Background.copy(alpha = 0.7f), HubColors.Gold.copy(alpha = 0.35f))
                    .padding(6.dp),
            ) {
                HubIcon(R.drawable.ic_lock, 15.dp, HubColors.Gold)
            }
        }
    }
}

// endregion

// region Recently solved

@Composable
fun RecentPuzzleCard(puzzle: Puzzle, index: Int, onClick: () -> Unit) {
    val entrance = rememberEntrance(minOf(index, 10) * 50L, tween(300, easing = HubEasing.Out))
    Column(
        Modifier
            .width(140.dp)
            .graphicsLayer {
                alpha = entrance.value
                translationX = -10.dp.toPx() * (1 - entrance.value)
            }
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Box(
            Modifier
                .size(140.dp)
                .card(color = HubColors.Surface, border = HubColors.Success.copy(alpha = 0.3f), borderWidth = 1.5.dp),
            contentAlignment = Alignment.Center,
        ) {
            PuzzleThumbnail(puzzle, Modifier.size(120.dp).clip(RoundedCornerShape(6.dp)))
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-8).dp, y = 8.dp)
                    .size(28.dp)
                    .background(HubColors.Success, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                HubIcon(R.drawable.ic_check, 17.dp, Color.White)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.puzzle_number, puzzle.id),
                color = HubColors.TextPrimary,
                style = HubType.sans(13, HubType.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            RatingBadge(puzzle.rating)
        }
    }
}

@Composable
fun NothingSolvedCard(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 100.dp).card().padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(56.dp).background(HubColors.Success.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HubIcon(R.drawable.ic_check_circle_outline, 32.dp, HubColors.Success.copy(alpha = 0.5f))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.home_recent_empty_title),
                color = HubColors.TextPrimary,
                style = HubType.sans(15, HubType.SemiBold),
            )
            Text(stringResource(R.string.home_recent_empty_subtitle), color = HubColors.TextSecondary, style = HubType.sans(13))
        }
    }
}

// endregion
