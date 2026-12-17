package com.sebastianstrus.chesshub.ui.library

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.components.GlassButton
import com.sebastianstrus.chesshub.ui.components.HubTextField
import com.sebastianstrus.chesshub.ui.components.LargeTitleScaffold
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.navigation.Screen
import com.sebastianstrus.chesshub.ui.puzzles.style
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** All puzzle categories. */
@Composable
fun LibraryScreen(onOpen: (Screen) -> Unit, onUnlock: () -> Unit) {
    val viewModel = hubViewModel { LibraryViewModel(puzzles, premium) }
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var isFindingById by rememberSaveable { mutableStateOf(false) }

    val resources = LocalResources.current
    val matching = remember(categories, query, LocalConfiguration.current) {
        val text = query.trim()
        categories.filter { (theme) ->
            text.isEmpty() ||
                resources.getString(theme.style.title).contains(text, ignoreCase = true) ||
                resources.getString(theme.style.description).contains(text, ignoreCase = true)
        }
    }

    val focus = LocalFocusManager.current
    val list = rememberLazyListState()
    LaunchedEffect(list.isScrollInProgress) { if (list.isScrollInProgress) focus.clearFocus() }

    LargeTitleScaffold(
        title = stringResource(R.string.common_puzzles),
        modifier = Modifier.pointerInput(Unit) { detectTapGestures { focus.clearFocus() } },
        list = list,
        actions = {
            GlassButton(
                R.drawable.ic_search,
                stringResource(R.string.library_find_by_id),
                onClick = { if (isPremium) isFindingById = true else onUnlock() },
                tint = HubColors.Gold,
            )
        },
    ) {
        item(key = "search") {
            HubTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.library_search_placeholder),
                icon = R.drawable.ic_search,
                modifier = Modifier.padding(bottom = Spacing.sm),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onSubmit = { focus.clearFocus() },
            )
        }
        items(matching, key = { it.theme }) { category ->
            CategoryListRow(
                category,
                onClick = {
                    focus.clearFocus()
                    if (category.isLocked) onUnlock() else onOpen(Screen.PuzzleList(category.theme))
                },
            )
        }
    }

    if (isFindingById) {
        FindPuzzleSheet(
            find = viewModel::findPuzzle,
            onFound = { onOpen(Screen.Solver(it.id)) },
            onDismiss = { isFindingById = false },
        )
    }
}
