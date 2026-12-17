package com.sebastianstrus.chesshub.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sebastianstrus.chesshub.di.AppContainer
import com.sebastianstrus.chesshub.di.LocalAppContainer

/**
 * The view model of the current screen; [create] builds it from the objects of the app. What it puts
 * into the [SavedStateHandle] survives the death of the process.
 */
@Composable
inline fun <reified T : ViewModel> hubViewModel(crossinline create: AppContainer.(SavedStateHandle) -> T): T {
    val container = LocalAppContainer.current
    return viewModel { container.create(createSavedStateHandle()) }
}
