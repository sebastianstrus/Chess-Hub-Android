package com.sebastianstrus.chesshub.ui.puzzles

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.ui.board.PuzzleThumbnail
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.RatingBadge
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.springOf

/** A puzzle in a list. [number] is its place in the list, starting with 1. */
@Composable
fun PuzzleRow(
    puzzle: Puzzle,
    number: Int,
    isSolved: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Small phones need the room for the text.
    val gap = if (LocalWindowInfo.current.containerDpSize.width < 380.dp) 10.dp else Spacing.md
    Row(
        modifier
            .fillMaxWidth()
            .card(Radius.lg, border = if (isSolved) HubColors.Success.copy(alpha = 0.25f) else HubColors.Border)
            .clickable(onClick = onClick)
            .padding(horizontal = gap, vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).card(Radius.sm, HubColors.Surface), contentAlignment = Alignment.Center) {
            if (isSolved) {
                HubIcon(
                    R.drawable.ic_check,
                    19.dp,
                    HubColors.Success,
                    contentDescription = stringResource(R.string.common_solved),
                )
            } else {
                Text(
                    stringResource(R.string.common_number_hash, number),
                    modifier = Modifier.padding(horizontal = 3.dp).shrinkToFit(),
                    color = HubColors.TextTertiary,
                    style = HubType.mono(12, HubType.Bold),
                    maxLines = 1,
                )
            }
        }
        Box(Modifier.size(56.dp).card(Radius.sm, HubColors.Surface), contentAlignment = Alignment.Center) {
            PuzzleThumbnail(puzzle, Modifier.size(44.dp).clip(RoundedCornerShape(3.dp)))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.puzzle_number, puzzle.id),
                modifier = Modifier.shrinkToFit(),
                color = HubColors.TextPrimary,
                style = HubType.sans(15, HubType.SemiBold),
                maxLines = 1,
            )
            RatingBadge(puzzle.rating)
            Text(
                pluralStringResource(R.plurals.puzzle_moves_count, puzzle.solution.size, puzzle.solution.size),
                color = HubColors.TextTertiary,
                style = HubType.sans(12),
                maxLines = 1,
            )
        }
        FavoriteIcon(
            isFavorite,
            size = 21.dp,
            modifier = Modifier.clickable(
                interactionSource = null,
                indication = ripple(bounded = false, radius = 22.dp),
                role = Role.Button,
                onClick = onToggleFavorite,
            ),
        )
        HubIcon(R.drawable.ic_chevron_forward, 15.dp, HubColors.TextTertiary)
    }
}

/** A heart that fills up when the puzzle becomes a favourite. */
@Composable
fun FavoriteIcon(isFavorite: Boolean, size: Dp, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = isFavorite,
        modifier = modifier,
        transitionSpec = {
            (scaleIn(springOf(0.3f, 0.6f), initialScale = 0.6f) + fadeIn(tween(120))) togetherWith
                (scaleOut(springOf(0.3f, 0.8f), targetScale = 0.6f) + fadeOut(tween(120)))
        },
        label = "favourite",
    ) { filled ->
        HubIcon(
            if (filled) R.drawable.ic_heart else R.drawable.ic_heart_outline,
            size,
            if (filled) HubColors.Danger else HubColors.TextTertiary,
            contentDescription = stringResource(if (filled) R.string.action_remove_favorite else R.string.action_add_favorite),
        )
    }
}

/** Shown instead of a list without puzzles. */
@Composable
fun EmptyPuzzles(message: String, modifier: Modifier = Modifier, @DrawableRes icon: Int = R.drawable.ic_grid_outline) {
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Box(Modifier.size(100.dp).card(radius = 50.dp), contentAlignment = Alignment.Center) {
            HubIcon(icon, 50.dp, HubColors.TextTertiary)
        }
        Text(
            message,
            modifier = Modifier.padding(horizontal = Spacing.xl),
            color = HubColors.TextTertiary,
            style = HubType.sans(15),
            textAlign = TextAlign.Center,
        )
    }
}
