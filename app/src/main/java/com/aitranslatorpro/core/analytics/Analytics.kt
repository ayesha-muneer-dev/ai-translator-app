package com.aitranslatorpro.core.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Thin wrapper over Firebase Analytics. Call [init] once from Application.onCreate.
 * Never pass the user's own text (translations, notes, search words) as a parameter,
 * only things like language names, lengths and counts.
 */
object Analytics {

    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        analytics = FirebaseAnalytics.getInstance(context.applicationContext)
    }

    fun screen(name: String) {
        log(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            FirebaseAnalytics.Param.SCREEN_NAME to name,
            FirebaseAnalytics.Param.SCREEN_CLASS to name
        )
    }

    fun log(event: String, vararg params: Pair<String, Any?>) {
        val bundle = Bundle()
        params.forEach { (key, value) ->
            when (value) {
                null -> Unit
                is Int -> bundle.putLong(key, value.toLong())
                is Long -> bundle.putLong(key, value)
                is Boolean -> bundle.putString(key, value.toString())
                else -> bundle.putString(key, value.toString().take(100))
            }
        }
        analytics?.logEvent(event, bundle)
    }
}
