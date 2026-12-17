package com.sebastianstrus.chesshub.billing

import android.content.Context
import com.sebastianstrus.chesshub.data.storage.PersistedState
import kotlinx.coroutines.CoroutineScope

fun createPremiumRepository(context: Context, saved: PersistedState<Boolean>, scope: CoroutineScope): PremiumRepository =
    PlayPremiumRepository(context, saved, scope)
