package com.aitranslatorpro.core.config

import android.util.Log
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Feature switches controlled from the Firebase console. A missing/unfetched value means "on". */
data class FeatureFlags(
    val aiChat: Boolean = true,
    val talkingTranslator: Boolean = true,
    val cameraTranslator: Boolean = true,
    val dictionary: Boolean = true,
    val documentTranslator: Boolean = true,
    val phrasebook: Boolean = true
)

class RemoteConfigManager {

    private val remoteConfig = FirebaseRemoteConfig.getInstance()
    private val _flags = MutableStateFlow(FeatureFlags())
    val flags: StateFlow<FeatureFlags> = _flags.asStateFlow()

    fun start(debug: Boolean = false) {
        remoteConfig.setConfigSettingsAsync(
            FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(if (debug) 0L else FETCH_INTERVAL_SECONDS)
                .build()
        )
        remoteConfig.setDefaultsAsync(
            mapOf(
                KEY_AI_CHAT to true,
                KEY_TALKING_TRANSLATOR to true,
                KEY_CAMERA_TRANSLATOR to true,
                KEY_DICTIONARY to true,
                KEY_DOCUMENT_TRANSLATOR to true,
                KEY_PHRASEBOOK to true
            )
        ).addOnCompleteListener {
            publish() // defaults + anything fetched earlier
            fetch()
            listenForRealtimeUpdates()
        }
    }

    private fun fetch() {
        remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
            if (task.isSuccessful) publish() else Log.w(TAG, "Remote Config fetch failed", task.exception)
        }
    }

    /** Pushes console changes to a running app, so a switch flips without a restart. */
    private fun listenForRealtimeUpdates() {
        remoteConfig.addOnConfigUpdateListener(object : ConfigUpdateListener {
            override fun onUpdate(configUpdate: ConfigUpdate) {
                remoteConfig.activate().addOnCompleteListener { publish() }
            }

            override fun onError(error: FirebaseRemoteConfigException) {
                Log.w(TAG, "Remote Config realtime listener error", error)
            }
        })
    }

    private fun publish() {
        _flags.value = FeatureFlags(
            aiChat = remoteConfig.getBoolean(KEY_AI_CHAT),
            talkingTranslator = remoteConfig.getBoolean(KEY_TALKING_TRANSLATOR),
            cameraTranslator = remoteConfig.getBoolean(KEY_CAMERA_TRANSLATOR),
            dictionary = remoteConfig.getBoolean(KEY_DICTIONARY),
            documentTranslator = remoteConfig.getBoolean(KEY_DOCUMENT_TRANSLATOR),
            phrasebook = remoteConfig.getBoolean(KEY_PHRASEBOOK)
        )
        Log.d(TAG, "Feature flags: ${_flags.value}")
        Log.d(TAG, "fetchStatus=${remoteConfig.info.lastFetchStatus} sources=${remoteConfig.all.mapValues { it.value.source }}")
    }

    companion object {
        private const val TAG = "RemoteConfig"
        private const val FETCH_INTERVAL_SECONDS = 3600L

        const val KEY_AI_CHAT = "ai_chat_enabled"
        const val KEY_TALKING_TRANSLATOR = "talking_translator_enabled"
        const val KEY_CAMERA_TRANSLATOR = "camera_translator_enabled"
        const val KEY_DICTIONARY = "dictionary_enabled"
        const val KEY_DOCUMENT_TRANSLATOR = "document_translator_enabled"
        const val KEY_PHRASEBOOK = "phrasebook_enabled"
    }
}
