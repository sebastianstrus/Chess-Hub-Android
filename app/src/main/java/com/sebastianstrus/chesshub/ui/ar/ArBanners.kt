package com.sebastianstrus.chesshub.ui.ar

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.RoundButton
import com.sebastianstrus.chesshub.ui.components.clearGlass
import com.sebastianstrus.chesshub.ui.solver.SolverPhase
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** Tells the player what to do next. */
@Composable
fun InstructionBanner(
    @DrawableRes icon: Int,
    message: String,
    detail: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) = GlassBanner(modifier) {
    HubIcon(icon, 20.dp, HubColors.Gold)
    Column(
        Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(message, color = HubColors.TextPrimary, style = HubType.sans(13, HubType.SemiBold))
        if (detail != null) Text(detail, color = HubColors.TextPrimary, style = HubType.sans(12))
    }
    RoundButton(
        R.drawable.ic_close,
        stringResource(R.string.ar_instruction_dismiss),
        tint = HubColors.TextSecondary,
        color = HubColors.SurfaceElevated,
        border = HubColors.Border,
        onClick = onDismiss,
        size = 24.dp,
    )
}

/** How the puzzle has ended and how it can go on. */
@Composable
fun ArResultBanner(viewModel: AugmentedRealityViewModel, phase: SolverPhase, modifier: Modifier = Modifier) = GlassBanner(modifier) {
    val isSolved = phase == SolverPhase.SOLVED
    val color = if (isSolved) HubColors.Success else HubColors.Danger
    HubIcon(if (isSolved) R.drawable.ic_check_circle else R.drawable.ic_close_circle, 24.dp, color)
    Column(
        Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            stringResource(if (isSolved) R.string.solver_solved_title else R.string.solver_failed_title),
            color = color,
            style = HubType.sans(15, HubType.Bold),
        )
        Text(
            stringResource(if (isSolved) R.string.solver_solved_body else R.string.solver_failed_body),
            color = HubColors.TextPrimary,
            style = HubType.sans(12),
        )
    }
    if (!isSolved) {
        RoundButton(
            R.drawable.ic_close,
            stringResource(R.string.action_close),
            tint = HubColors.TextSecondary,
            color = HubColors.SurfaceElevated,
            border = HubColors.Border,
            onClick = viewModel::dismissFailure,
        )
    } else if (!viewModel.isAdvancing) {
        RoundButton(
            R.drawable.ic_retry,
            stringResource(R.string.action_retry),
            tint = HubColors.TextSecondary,
            color = HubColors.SurfaceElevated,
            border = HubColors.Border,
            onClick = viewModel::retry,
        )
        viewModel.nextPuzzle?.let { next ->
            RoundButton(
                R.drawable.ic_arrow_forward,
                stringResource(R.string.action_next_puzzle),
                tint = Color.White,
                color = HubColors.Success,
                border = Color.Transparent,
                onClick = { viewModel.show(next) },
            )
        }
    }
}

@Composable
private fun GlassBanner(modifier: Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier
        .widthIn(max = 560.dp)
        .fillMaxWidth()
        .clearGlass(RoundedCornerShape(Radius.md))
        .padding(Spacing.md),
    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
)
