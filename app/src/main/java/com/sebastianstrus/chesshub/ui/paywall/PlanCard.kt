package com.sebastianstrus.chesshub.ui.paywall

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.billing.PlanOffer
import com.sebastianstrus.chesshub.billing.PremiumPlan
import com.sebastianstrus.chesshub.ui.components.LimitedFontScale
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient

/** One of the ways to buy premium. */
@Composable
fun PlanCard(offer: PlanOffer, isSelected: Boolean, onSelect: () -> Unit) {
    val highlight = if (isSelected) {
        diagonalGradient(HubColors.Gold.copy(alpha = 0.10f), HubColors.Gold.copy(alpha = 0.02f))
    } else {
        diagonalGradient(HubColors.SurfaceElevated, HubColors.SurfaceElevated)
    }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .card(
                    Radius.lg,
                    border = if (isSelected) HubColors.Gold else HubColors.Border,
                    borderWidth = if (isSelected) 1.5.dp else 1.dp,
                )
                .background(highlight)
                .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
                .padding(Spacing.md)
                .heightIn(min = 60.dp),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioMark(isSelected)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    offer.name,
                    modifier = Modifier.shrinkToFit(),
                    color = HubColors.TextPrimary,
                    style = HubType.sans(15, HubType.SemiBold),
                    maxLines = 1,
                )
                if (offer.hasFreeWeek) TrialBadge()
                Text(stringResource(offer.plan.billing), color = HubColors.TextTertiary, style = HubType.sans(12))
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RoundedText(offer.price, 17, HubColors.TextPrimary)
                Text(
                    stringResource(offer.plan.period),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(10, tracking = 0.05.em),
                    maxLines = 1,
                )
            }
        }
        if (offer.plan == PremiumPlan.YEARLY) {
            BestValueBadge(Modifier.align(Alignment.TopEnd).offset(x = -Spacing.md, y = (-4).dp))
        }
    }
}

@Composable
private fun BestValueBadge(modifier: Modifier) = LimitedFontScale {
    Text(
        stringResource(R.string.paywall_best_value),
        modifier = modifier
            .background(Brush.horizontalGradient(listOf(HubColors.GoldLight, HubColors.Gold)), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        color = HubColors.Background,
        style = HubType.sans(10, HubType.Bold, tracking = 0.08.em),
        maxLines = 1,
    )
}

private val PremiumPlan.billing: Int
    get() = when (this) {
        PremiumPlan.MONTHLY -> R.string.paywall_billed_monthly
        PremiumPlan.YEARLY -> R.string.paywall_billed_yearly
        PremiumPlan.LIFETIME -> R.string.paywall_one_time
    }

private val PremiumPlan.period: Int
    get() = when (this) {
        PremiumPlan.MONTHLY -> R.string.paywall_per_month
        PremiumPlan.YEARLY -> R.string.paywall_per_year
        PremiumPlan.LIFETIME -> R.string.paywall_lifetime
    }

@Composable
private fun RadioMark(isSelected: Boolean) {
    Box(
        Modifier.size(22.dp).border(2.dp, if (isSelected) HubColors.Gold else HubColors.Border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) Spacer(Modifier.size(12.dp).background(HubColors.Gold, CircleShape))
    }
}

@Composable
private fun TrialBadge() = Text(
    stringResource(R.string.paywall_trial_badge),
    modifier = Modifier
        .shrinkToFit()
        .card(radius = 100.dp, color = HubColors.Success.copy(alpha = 0.15f), border = HubColors.Success.copy(alpha = 0.4f))
        .padding(horizontal = 6.dp, vertical = 2.dp),
    color = HubColors.Success,
    style = HubType.sans(10, HubType.Bold),
    maxLines = 1,
)
