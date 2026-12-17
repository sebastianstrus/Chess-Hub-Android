package com.sebastianstrus.chesshub.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType

/** A message with one or two buttons. Every button closes it. */
@Composable
fun HubAlert(
    title: String,
    text: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit = {},
    confirmColor: Color = HubColors.Gold,
    dismissLabel: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = HubType.sans(18, HubType.SemiBold)) },
        text = { Text(text, style = HubType.sans(14)) },
        confirmButton = {
            AlertButton(confirmLabel, confirmColor) {
                onDismiss()
                onConfirm()
            }
        },
        dismissButton = dismissLabel?.let { { AlertButton(it, HubColors.TextPrimary, onDismiss) } },
        containerColor = HubColors.SurfaceElevated,
        titleContentColor = HubColors.TextPrimary,
        textContentColor = HubColors.TextSecondary,
        tonalElevation = 0.dp,
    )
}

@Composable
fun AlertButton(label: String, color: Color, onClick: () -> Unit) {
    TextButton(onClick, colors = ButtonDefaults.textButtonColors(contentColor = color)) {
        Text(label, style = HubType.sans(15, HubType.SemiBold))
    }
}
