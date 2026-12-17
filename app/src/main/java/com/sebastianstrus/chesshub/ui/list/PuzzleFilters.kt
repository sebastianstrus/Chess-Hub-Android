package com.sebastianstrus.chesshub.ui.list

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.RatingRange
import com.sebastianstrus.chesshub.data.puzzles.SolvedFilter
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.HubSheet
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

// region Rating

private val RatingRange.title: String
    @Composable get() = if (this == RatingRange.ALL) stringResource(R.string.list_all_levels) else label

private val RatingRange.icon: Int
    get() = when (this) {
        RatingRange.ALL -> R.drawable.ic_grid_outline
        RatingRange.BEGINNER -> R.drawable.ic_leaf
        RatingRange.INTERMEDIATE -> R.drawable.ic_star
        RatingRange.ADVANCED -> R.drawable.ic_flame_outline
        RatingRange.EXPERT -> R.drawable.ic_flame
        RatingRange.MASTER -> R.drawable.ic_crown
        RatingRange.GRANDMASTER -> R.drawable.ic_trophy
    }

@Composable
fun RatingFilterButton(rating: RatingRange, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilterButton(R.drawable.ic_tune, isActive = rating != RatingRange.ALL, onClick, modifier) { color ->
        Text(rating.title, Modifier.weight(1f).shrinkToFit(), color = color, style = HubType.sans(14), maxLines = 1)
    }
}

/** Lets the user choose a band of ratings and closes by itself. */
@Composable
fun RatingFilterSheet(selected: RatingRange, onSelect: (RatingRange) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    HubSheet(stringResource(R.string.list_filter_by_rating), stringResource(R.string.common_done), onDismiss) { close ->
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(Spacing.lg).selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            for (rating in RatingRange.entries) {
                RatingRangeCard(
                    rating = rating,
                    isSelected = rating == selected,
                    onClick = {
                        onSelect(rating)
                        scope.launch {
                            delay(200.milliseconds)
                            close {}
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun RatingRangeCard(rating: RatingRange, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .card(
                Radius.lg,
                border = if (isSelected) HubColors.Gold.copy(alpha = 0.4f) else HubColors.Border,
                borderWidth = 1.5.dp,
            )
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val background = if (isSelected) HubColors.Gold.copy(alpha = 0.15f) else HubColors.Surface
        Box(Modifier.size(44.dp).card(Radius.sm, background, border = background), contentAlignment = Alignment.Center) {
            HubIcon(rating.icon, 24.dp, if (isSelected) HubColors.Gold else HubColors.TextSecondary)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(rating.title, color = HubColors.TextPrimary, style = HubType.sans(16, HubType.SemiBold))
            Text(
                if (rating == RatingRange.ALL) {
                    stringResource(R.string.list_show_all)
                } else {
                    stringResource(R.string.puzzle_rating_text, rating.label)
                },
                color = HubColors.TextTertiary,
                style = HubType.sans(13),
            )
        }
        if (isSelected) HubIcon(R.drawable.ic_check_circle, 24.dp, HubColors.Gold)
    }
}

// endregion

// region Solved or not

private val SolvedFilter.title: Int
    get() = when (this) {
        SolvedFilter.ALL -> R.string.common_all
        SolvedFilter.UNSOLVED -> R.string.common_unsolved
        SolvedFilter.SOLVED -> R.string.common_solved
    }

private val SolvedFilter.icon: Int
    get() = when (this) {
        SolvedFilter.ALL -> R.drawable.ic_layers_outline
        SolvedFilter.UNSOLVED -> R.drawable.ic_circle_dashed
        SolvedFilter.SOLVED -> R.drawable.ic_check_circle
    }

/** @param modifier limits the width, if there is little room for the longest choice. */
@Composable
fun SolvedFilterMenu(selected: SolvedFilter, onSelect: (SolvedFilter) -> Unit, modifier: Modifier = Modifier) {
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        FilterButton(selected.icon, isActive = selected != SolvedFilter.ALL, onClick = { isOpen = true }) { color ->
            Box(Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
                // As wide as the longest choice, so the button keeps its size.
                for (filter in SolvedFilter.entries) {
                    Text(
                        stringResource(filter.title),
                        Modifier.shrinkToFit().alpha(0f).clearAndSetSemantics {},
                        style = HubType.sans(14),
                        maxLines = 1,
                    )
                }
                Text(
                    stringResource(selected.title),
                    Modifier.shrinkToFit(),
                    color = color,
                    style = HubType.sans(14),
                    maxLines = 1,
                )
            }
        }
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            shape = RoundedCornerShape(Radius.lg),
            containerColor = HubColors.SurfaceElevated,
            border = BorderStroke(1.dp, HubColors.Border),
        ) {
            for (filter in SolvedFilter.entries) {
                DropdownMenuItem(
                    text = { Text(stringResource(filter.title), style = HubType.sans(16)) },
                    onClick = {
                        isOpen = false
                        onSelect(filter)
                    },
                    leadingIcon = {
                        val isSelected = filter == selected
                        HubIcon(
                            icon = if (isSelected) R.drawable.ic_check else filter.icon,
                            size = 20.dp,
                            tint = if (isSelected) HubColors.Gold else HubColors.TextPrimary,
                        )
                    },
                    colors = MenuDefaults.itemColors(textColor = HubColors.TextPrimary),
                )
            }
        }
    }
}

// endregion

@Composable
private fun FilterButton(
    @DrawableRes icon: Int,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable RowScope.(color: Color) -> Unit,
) {
    val color = if (isActive) HubColors.Gold else HubColors.TextSecondary
    Row(
        modifier
            .card(border = if (isActive) HubColors.Gold.copy(alpha = 0.4f) else HubColors.Border)
            .clickable(role = Role.DropdownList, onClick = onClick)
            .heightIn(min = 34.dp)
            .padding(horizontal = Spacing.md, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubIcon(icon, 18.dp, color)
        label(color)
        HubIcon(R.drawable.ic_chevron_down, 15.dp, color)
    }
}
