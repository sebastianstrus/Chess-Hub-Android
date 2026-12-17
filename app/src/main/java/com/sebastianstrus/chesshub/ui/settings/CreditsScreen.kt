package com.sebastianstrus.chesshub.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.components.LargeTitleScaffold
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType

/** Credits are legal texts about other people's work, so they are not translated. */
private class Credit(val name: String, val author: String, val license: String)

private val chessAssets = listOf(
    Credit("cburnett Set", "Created by Colin M.L. Burnett.", "Licensed under CC BY-SA 3.0 / GPL."),
    Credit("Merida Set", "Created by Armando H. Marroquin.", "Licensed under GNU General Public License v2+ (GPLv2+)."),
    Credit("Kosal Set", "Created by Kosal Sen / Philatype.", "Licensed under CC BY 4.0."),
    Credit("Kaneo Set", "Created by Kadagaden.", "Open Source / Permissive License."),
    Credit("Chessnut Set", "Created by Alexis Luengas.", "Licensed under Apache License 2.0."),
    Credit("Celtic & Fantasy Sets", "Created by Maurizio Monge.", "Licensed under MIT License / LGPL."),
    Credit("RhosGFX Set", "Created by RhosGFX.", "Dedicated to the Public Domain (CC0 1.0)."),
    Credit(
        "Chess Puzzles Data",
        "Sourced from Lichess.org. Puzzles are generated from games played by the Lichess community.",
        "Licensed under CC0 1.0 Universal (Public Domain).",
    ),
    Credit("3D Chess Set", "Created by Riley Queen via Poly Haven.", "Dedicated to the Public Domain (CC0 1.0)."),
    Credit("Inter Font", "Created by The Inter Project Authors.", "Licensed under SIL Open Font License 1.1."),
    Credit("STIX Two Fonts", "Created by The STIX Fonts Project Authors.", "Licensed under SIL Open Font License 1.1."),
    Credit("Material Icons", "Created by Google.", "Licensed under Apache License 2.0."),
    // Google asks for this sentence in every app with augmented reality.
    Credit(
        "Google Play Services for AR",
        "Augmented Reality in this application runs on Google Play Services for AR (ARCore), which is provided by Google " +
            "and governed by the Google Privacy Policy.",
        "policies.google.com/privacy",
    ),
)

@Composable
fun CreditsScreen(onBack: () -> Unit) {
    LargeTitleScaffold(stringResource(R.string.settings_attributions), onBack = onBack, margin = 20.dp, gap = 20.dp) {
        item(key = "credits") {
            SettingsSection {
                chessAssets.forEachIndexed { index, credit ->
                    if (index > 0) SettingsDivider()
                    Column(SettingsRowPadding.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            credit.name,
                            modifier = Modifier.semantics { heading() },
                            color = HubColors.TextPrimary,
                            style = HubType.sans(17),
                        )
                        Text(credit.author, color = HubColors.TextSecondary, style = HubType.sans(12))
                        Text(credit.license, color = HubColors.TextSecondary, style = HubType.sans(12))
                    }
                }
            }
        }
    }
}
