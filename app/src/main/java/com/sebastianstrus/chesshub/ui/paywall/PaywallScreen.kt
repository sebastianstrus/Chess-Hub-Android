package com.sebastianstrus.chesshub.ui.paywall

import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.billing.Offers
import com.sebastianstrus.chesshub.billing.PlanOffer
import com.sebastianstrus.chesshub.ui.components.GlowingIcon
import com.sebastianstrus.chesshub.ui.components.HubAlert
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.chessPattern
import com.sebastianstrus.chesshub.ui.components.rememberEntrance
import com.sebastianstrus.chesshub.ui.components.riseIn
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.components.softShadow
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.openWebPage
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient

private const val PRIVACY_POLICY = "https://sebastianstrus.com/documents/chess-hub/privacy-policy.html"
private const val TERMS_OF_USE = "https://play.google.com/about/play-terms/index.html"

/** Presents premium and sells it. Closes itself as soon as the user has premium. */
@Composable
fun PaywallScreen(onClose: () -> Unit) {
    val viewModel = hubViewModel { PaywallViewModel(premium) }
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val offers by viewModel.offers.collectAsStateWithLifecycle()

    LaunchedEffect(isPremium) { if (isPremium) onClose() }

    Box(
        Modifier
            .fillMaxSize()
            .background(diagonalGradient(HubColors.Background, Color(0xFF141018), HubColors.Background))
            .chessPattern(0.03f),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = Spacing.lg)
                .padding(top = Spacing.sm, bottom = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Header()
            Features()
            Plans(offers, viewModel)
            PurchaseButton(offers, viewModel)
            Links(onRestore = viewModel::restore)
        }
        CloseButton(onClose, Modifier.align(Alignment.TopEnd).safeDrawingPadding())
    }
    viewModel.message?.let { PaywallAlert(it, onDismiss = viewModel::dismissMessage) }
}

@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier) {
    // The circle is small, but the area that reacts to a tap is not.
    Box(
        modifier
            .padding(Spacing.sm)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(32.dp).card(16.dp, HubColors.SurfaceElevated.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center,
        ) {
            HubIcon(
                R.drawable.ic_close,
                17.dp,
                HubColors.TextSecondary,
                contentDescription = stringResource(R.string.action_close),
            )
        }
    }
}

// region Presentation

@Composable
private fun Header() {
    val entrance = rememberEntrance()
    Column(
        Modifier.padding(top = Spacing.xs).riseIn(entrance),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Box(
            Modifier
                .size(110.dp)
                .background(Brush.radialGradient(listOf(HubColors.Gold.copy(alpha = 0.35f), Color.Transparent))),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(68.dp).card(34.dp, HubColors.Gold.copy(alpha = 0.12f), HubColors.Gold.copy(alpha = 0.4f)),
            )
            GlowingIcon(
                R.drawable.ic_crown,
                38.dp,
                tint = HubColors.Gold,
                glow = HubColors.Gold.copy(alpha = 0.6f),
                softness = 10.dp,
            )
            HubIcon(R.drawable.ic_crown, 38.dp, HubColors.GoldLight, Modifier.fadeDown())
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                stringResource(R.string.paywall_title),
                modifier = Modifier.semantics { heading() },
                style = HubType.serif(24).copy(brush = diagonalGradient(HubColors.TextPrimary, HubColors.GoldLight)),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.paywall_headline),
                color = HubColors.TextSecondary,
                style = HubType.sans(13),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Hides the content towards its lower edge. */
private fun Modifier.fadeDown(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent)), blendMode = BlendMode.DstIn)
    }

@Composable
private fun Features() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Feature(
            R.drawable.ic_grid,
            stringResource(R.string.paywall_feature_categories),
            stringResource(R.string.paywall_feature_categories_body),
        )
        Feature(
            R.drawable.ic_bolt,
            stringResource(R.string.paywall_feature_rush),
            stringResource(R.string.paywall_feature_rush_body),
        )
        Feature(
            R.drawable.ic_heart,
            stringResource(R.string.paywall_feature_favorites),
            stringResource(R.string.paywall_feature_favorites_body),
        )
    }
}

@Composable
private fun Feature(@DrawableRes icon: Int, title: String, description: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .card(Radius.md, HubColors.SurfaceElevated.copy(alpha = 0.5f), HubColors.Border.copy(alpha = 0.6f))
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).card(Radius.sm, HubColors.Gold.copy(alpha = 0.15f), HubColors.Gold.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center,
        ) {
            HubIcon(icon, 18.dp, HubColors.Gold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, color = HubColors.TextPrimary, style = HubType.sans(13, HubType.SemiBold))
            Text(
                description,
                color = HubColors.TextSecondary,
                style = HubType.sans(11),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// endregion

// region Purchase

@Composable
private fun Plans(offers: Offers, viewModel: PaywallViewModel) {
    when (offers) {
        is Offers.Available -> Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            for (offer in offers.plans) {
                PlanCard(
                    offer,
                    isSelected = offer.plan == viewModel.selectedPlan,
                    onSelect = { viewModel.selectedPlan = offer.plan },
                )
            }
        }
        Offers.Loading -> Row(
            Modifier.padding(vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(18.dp), color = HubColors.Gold, strokeWidth = 2.dp)
            Text(stringResource(R.string.paywall_loading), color = HubColors.TextTertiary, style = HubType.sans(13))
        }
        // The button below tries again and explains what is wrong.
        Offers.Unavailable -> Unit
    }
}

@Composable
private fun PurchaseButton(offers: Offers, viewModel: PaywallViewModel) {
    val activity = LocalActivity.current
    val offer = (offers as? Offers.Available)?.plans?.find { it.plan == viewModel.selectedPlan }
    val shape = RoundedCornerShape(Radius.md)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Box(
            Modifier
                .alpha(if (offer == null) 0.6f else 1f)
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .softShadow(shape, HubColors.Gold.copy(alpha = 0.4f), softness = 16.dp, y = 6.dp)
                .clip(shape)
                .background(diagonalGradient(HubColors.GoldLight, HubColors.Gold, HubColors.GoldDark))
                .clickable(enabled = !viewModel.isBusy && activity != null, role = Role.Button) {
                    activity?.let(viewModel::buy)
                }
                .padding(horizontal = Spacing.md, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (viewModel.isBusy) {
                CircularProgressIndicator(Modifier.size(22.dp), color = HubColors.Background, strokeWidth = 2.5.dp)
            } else {
                Text(
                    stringResource(if (offer?.hasFreeWeek == true) R.string.paywall_start_trial else R.string.common_continue),
                    color = HubColors.Background,
                    style = HubType.sans(16, HubType.Bold),
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (offer != null) {
            Text(
                offer.terms(),
                modifier = Modifier.padding(horizontal = Spacing.md),
                color = HubColors.TextTertiary,
                style = HubType.sans(11),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlanOffer.terms(): String = when {
    !plan.isSubscription -> stringResource(R.string.paywall_terms_one_time)
    hasFreeWeek -> stringResource(R.string.paywall_terms_trial, price)
    else -> stringResource(R.string.paywall_terms_renews, price)
}

// endregion

@Composable
private fun Links(onRestore: () -> Unit) {
    val context = LocalContext.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Link(stringResource(R.string.paywall_restore), onRestore, HubColors.Gold, size = 13)
        Row(Modifier.shrinkToFit(), verticalAlignment = Alignment.CenterVertically) {
            Link(stringResource(R.string.paywall_privacy), onClick = { context.openWebPage(PRIVACY_POLICY) })
            Text("·", color = HubColors.TextTertiary, style = HubType.sans(17))
            Link(stringResource(R.string.paywall_terms), onClick = { context.openWebPage(TERMS_OF_USE) })
        }
    }
}

@Composable
private fun Link(label: String, onClick: () -> Unit, color: Color = HubColors.TextTertiary, size: Int = 11) {
    Box(
        Modifier
            .clip(RoundedCornerShape(Radius.sm))
            .clickable(role = Role.Button, onClick = onClick)
            .height(32.dp)
            .padding(horizontal = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = color,
            style = HubType.sans(size, if (size > 11) HubType.SemiBold else HubType.Regular),
            textDecoration = TextDecoration.Underline,
            maxLines = 1,
        )
    }
}

@Composable
private fun PaywallAlert(message: PaywallMessage, onDismiss: () -> Unit) {
    val (title, text) = when (message) {
        PaywallMessage.PURCHASE_FAILED, PaywallMessage.STORE_UNAVAILABLE ->
            R.string.paywall_purchase_failed to R.string.paywall_unavailable
        PaywallMessage.PAYMENT_PENDING -> R.string.paywall_title to R.string.paywall_purchase_pending
        PaywallMessage.NOTHING_TO_RESTORE -> R.string.paywall_restore_empty_title to R.string.paywall_restore_empty_body
    }
    HubAlert(stringResource(title), stringResource(text), stringResource(R.string.common_ok), onDismiss)
}
