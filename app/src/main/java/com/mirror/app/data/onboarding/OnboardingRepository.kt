package com.mirror.app.data.onboarding

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class BiologyPool {
    MALE,
    FEMALE,
}

data class OnboardingState(
    val ageConfirmed: Boolean = false,
    val noticeAccepted: Boolean = false,
    val biologyPool: BiologyPool? = null,
    val complete: Boolean = false,
) {
    val canFinish: Boolean
        get() = ageConfirmed && noticeAccepted && biologyPool != null
}

class OnboardingRepository(private val dataStore: DataStore<Preferences>) {

    private object Keys {
        val AGE = booleanPreferencesKey("age_confirmed")
        val NOTICE = booleanPreferencesKey("notice_accepted")
        val POOL = stringPreferencesKey("biology_pool")
        val COMPLETE = booleanPreferencesKey("onboarding_complete")
    }

    val state: Flow<OnboardingState> = dataStore.data.map { prefs ->
        OnboardingState(
            ageConfirmed = prefs[Keys.AGE] ?: false,
            noticeAccepted = prefs[Keys.NOTICE] ?: false,
            biologyPool = prefs[Keys.POOL]?.let { stored ->
                runCatching { BiologyPool.valueOf(stored) }.getOrNull()
            },
            complete = prefs[Keys.COMPLETE] ?: false,
        )
    }

    suspend fun setAgeConfirmed(value: Boolean) {
        dataStore.edit { it[Keys.AGE] = value }
    }

    suspend fun setNoticeAccepted(value: Boolean) {
        dataStore.edit { it[Keys.NOTICE] = value }
    }

    suspend fun setBiologyPool(pool: BiologyPool) {
        dataStore.edit { it[Keys.POOL] = pool.name }
    }

    suspend fun completeOnboarding() {
        dataStore.edit { it[Keys.COMPLETE] = true }
    }

    suspend fun reset() {
        dataStore.edit { it.clear() }
    }
}
