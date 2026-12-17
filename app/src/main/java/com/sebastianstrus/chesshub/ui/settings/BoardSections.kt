package com.sebastianstrus.chesshub.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.data.settings.BoardTheme
import com.sebastianstrus.chesshub.data.settings.PieceSet
import com.sebastianstrus.chesshub.ui.board.drawable
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType

private val BoardTheme.title: Int
    @StringRes get() = when (this) {
        BoardTheme.CLASSIC -> R.string.board_theme_classic
        BoardTheme.WOOD -> R.string.board_theme_wood
        BoardTheme.WALNUT -> R.string.board_theme_walnut
        BoardTheme.BLUE -> R.string.board_theme_blue
        BoardTheme.TOURNAMENT -> R.string.board_theme_tournament
        BoardTheme.MIDNIGHT -> R.string.board_theme_midnight
    }

private val PieceSet.title: Int
    @StringRes get() = when (this) {
        PieceSet.CBURNETT -> R.string.piece_set_cburnett
        PieceSet.MERIDA -> R.string.piece_set_merida
        PieceSet.KOSAL -> R.string.piece_set_kosal
        PieceSet.KANEO -> R.string.piece_set_kaneo
        PieceSet.CHESSNUT -> R.string.piece_set_chessnut
        PieceSet.CELTIC -> R.string.piece_set_celtic
        PieceSet.FANTASY -> R.string.piece_set_fantasy
        PieceSet.RHOSGFX -> R.string.piece_set_rhosgfx
    }

@Composable
fun BoardThemeSection(selected: BoardTheme, onSelect: (BoardTheme) -> Unit) = OptionSection(
    title = stringResource(R.string.settings_board_theme),
    description = stringResource(R.string.settings_board_theme_description),
    options = BoardTheme.entries,
    selected = selected,
    label = { stringResource(it.title) },
    onSelect = onSelect,
) { theme ->
    val light = Color(theme.lightSquare)
    val dark = Color(theme.darkSquare)
    Column {
        for (row in listOf(light to dark, dark to light)) {
            Row(Modifier.weight(1f)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(row.first))
                Box(Modifier.weight(1f).fillMaxHeight().background(row.second))
            }
        }
    }
}

/** Every option shows the two kings of the set, one on each colour of the board. */
@Composable
fun PieceSetSection(selected: PieceSet, board: BoardTheme, onSelect: (PieceSet) -> Unit) = OptionSection(
    title = stringResource(R.string.settings_piece_set),
    description = stringResource(R.string.settings_piece_set_description),
    options = PieceSet.entries,
    selected = selected,
    label = { stringResource(it.title) },
    onSelect = onSelect,
) { set ->
    Row {
        for ((color, square) in listOf(PieceColor.WHITE to board.lightSquare, PieceColor.BLACK to board.darkSquare)) {
            Box(Modifier.weight(1f).fillMaxHeight().background(Color(square)), contentAlignment = Alignment.Center) {
                Image(
                    painterResource(set.drawable(Piece(color, PieceKind.KING))),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun <T> OptionSection(
    title: String,
    description: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    preview: @Composable (T) -> Unit,
) {
    SettingsSection {
        SettingsLabel(title, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), description)
        LazyRow(
            Modifier.selectableGroup(),
            state = rememberLazyListState(initialFirstVisibleItemIndex = (options.indexOf(selected) - 2).coerceAtLeast(0)),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(options) { option ->
                val isSelected = option == selected
                val shape = RoundedCornerShape(8.dp)
                Column(
                    Modifier.clip(shape).selectable(isSelected, role = Role.RadioButton) { onSelect(option) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(56.dp).clip(shape)) {
                        preview(option)
                        Box(
                            Modifier
                                .fillMaxSize()
                                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) HubColors.Gold else HubColors.Border, shape),
                        )
                    }
                    Text(
                        label(option),
                        color = if (isSelected) HubColors.Gold else HubColors.TextSecondary,
                        style = HubType.sans(12, if (isSelected) HubType.SemiBold else HubType.Regular),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
