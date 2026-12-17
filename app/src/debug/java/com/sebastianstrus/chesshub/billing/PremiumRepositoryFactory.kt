package com.sebastianstrus.chesshub.billing

import android.content.Context
import com.sebastianstrus.chesshub.BuildConfig
import com.sebastianstrus.chesshub.data.storage.PersistedState
import kotlinx.coroutines.CoroutineScope

/** Debug builds sell from a local catalogue, unless `chesshub.localBilling=false` is set in gradle.properties. */
fun createPremiumRepository(context: Context, saved: PersistedState<Boolean>, scope: CoroutineScope): PremiumRepository =
    if (BuildConfig.LOCAL_BILLING) LocalPremiumRepository(saved) else PlayPremiumRepository(context, saved, scope)
