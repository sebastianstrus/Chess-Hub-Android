package com.sebastianstrus.chesshub.localization

import android.content.Context
import android.content.res.Configuration
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.language.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LanguageResourcesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun everyLanguageFindsItsOwnTexts() {
        for (language in AppLanguage.entries) {
            val tag = context.localizedFor(language).getString(R.string.language_tag)
            assertEquals(language, AppLanguage.fromTag(tag))
        }
    }

    @Test
    fun arabicHebrewAndUrduAreMirrored() {
        val mirrored = AppLanguage.entries.filter {
            context.localizedFor(it).resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        }
        assertEquals(setOf("ar", "he", "ur"), mirrored.map { it.tag }.toSet())
    }

    private fun Context.localizedFor(language: AppLanguage): Context {
        val configuration = Configuration(resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(language.tag))
        return createConfigurationContext(configuration)
    }
}
