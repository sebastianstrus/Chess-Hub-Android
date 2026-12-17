package com.sebastianstrus.chesshub.data.language

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList

/**
 * Switches the language of the app. Android keeps the choice and also offers it in the system
 * settings, so there is nothing to store here.
 */
class LanguageManager(context: Context) {
    private val localeManager = context.getSystemService(LocaleManager::class.java)

    fun select(language: AppLanguage) {
        localeManager.applicationLocales = LocaleList.forLanguageTags(language.tag)
    }
}
