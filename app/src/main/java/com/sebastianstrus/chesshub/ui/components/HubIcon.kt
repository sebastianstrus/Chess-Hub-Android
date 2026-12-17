package com.sebastianstrus.chesshub.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun HubIcon(
    @DrawableRes icon: Int,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) = Icon(painterResource(icon), contentDescription, modifier.size(size), tint)

/** An icon surrounded by a soft glow of its own shape. */
@Composable
fun GlowingIcon(@DrawableRes icon: Int, size: Dp, tint: Color, glow: Color, softness: Dp, modifier: Modifier = Modifier) {
    Box(modifier) {
        HubIcon(icon, size, glow, Modifier.blur(softness / 0.577f, BlurredEdgeTreatment.Unbounded))
        HubIcon(icon, size, tint)
    }
}

/** A round glass button of the top bar. Choose [isClear] when a picture lies below it. */
@Composable
fun GlassButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    isClear: Boolean = false,
) {
    Box(
        modifier
            .size(44.dp)
            .then(if (isClear) Modifier.clearGlass(CircleShape) else Modifier.glassSurface(CircleShape))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HubIcon(icon, iconSize, tint, contentDescription = contentDescription)
    }
}

/** Several buttons that share one piece of glass. Fill it with [GlassGroupButton]s. */
@Composable
fun GlassGroup(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier.height(44.dp).glassSurface(CircleShape), verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
fun GlassGroupButton(@DrawableRes icon: Int, contentDescription: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp, 44.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HubIcon(icon, 24.dp, tint, contentDescription = contentDescription)
    }
}

/** A small round button inside a card. */
@Composable
fun RoundButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    tint: Color,
    color: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Box(
        modifier.size(size).card(size / 2, color, border).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        HubIcon(icon, size * 0.58f, tint, contentDescription = contentDescription)
    }
}
