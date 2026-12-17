package com.sebastianstrus.chesshub.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.WholeWords
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.label
import com.sebastianstrus.chesshub.ui.components.softShadow
import com.sebastianstrus.chesshub.ui.puzzles.PuzzleCategory
import com.sebastianstrus.chesshub.ui.puzzles.style
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing

@Composable
fun CategoryListRow(category: PuzzleCategory, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = category.theme.style
    Row(
        modifier
            .fillMaxWidth()
            .alpha(if (category.isLocked) 0.85f else 1f)
            .card(Radius.lg, border = if (category.isLocked) HubColors.Gold.copy(alpha = 0.35f) else HubColors.Border)
            .clickable(onClick = onClick)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tile = RoundedCornerShape(Radius.md)
        Box(
            Modifier
                .size(52.dp)
                .softShadow(tile, style.color.copy(alpha = 0.4f), softness = 8.dp, y = 4.dp)
                .background(style.gradient, tile),
            contentAlignment = Alignment.Center,
        ) {
            HubIcon(style.icon, 29.dp, Color.White)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            // The badge moves to the next line when a long name needs the whole width.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                val font = HubType.sans(16, HubType.SemiBold)
                Text(
                    stringResource(style.title),
                    color = HubColors.TextPrimary,
                    autoSize = WholeWords(font.fontSize),
                    style = font,
                )
                if (category.isLocked) PremiumBadge()
            }
            Text(
                stringResource(style.description),
                color = HubColors.TextTertiary,
                style = HubType.sans(13),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            RoundedText(
                stringResource(R.string.common_number, category.count),
                size = 18,
                color = if (category.isLocked) HubColors.TextSecondary else style.color,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(category.theme.difficulty.label),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(11),
                    maxLines = 1,
                )
                HubIcon(
                    if (category.isLocked) R.drawable.ic_lock else R.drawable.ic_chevron_forward,
                    size = 13.dp,
                    tint = if (category.isLocked) HubColors.Gold else HubColors.TextTertiary,
                )
            }
        }
    }
}

@Composable
private fun PremiumBadge() {
    Row(
        Modifier
            .card(100.dp, HubColors.Gold.copy(alpha = 0.12f), HubColors.Gold.copy(alpha = 0.4f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubIcon(R.drawable.ic_crown, 11.dp, HubColors.Gold)
        Text(
            stringResource(R.string.library_pro),
            color = HubColors.Gold,
            style = HubType.sans(9, HubType.SemiBold, tracking = 0.8.sp),
            maxLines = 1,
        )
    }
}
