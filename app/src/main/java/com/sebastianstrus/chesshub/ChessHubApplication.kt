package com.sebastianstrus.chesshub

import android.app.Application
import android.content.Context
import com.sebastianstrus.chesshub.di.AppContainer

class ChessHubApplication : Application() {
    val container by lazy { AppContainer(this) }
}

val Context.appContainer: AppContainer get() = (applicationContext as ChessHubApplication).container
