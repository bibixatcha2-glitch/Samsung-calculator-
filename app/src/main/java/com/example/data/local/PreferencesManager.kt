package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "samsung_calc_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val INSTALL_BANNER_DISMISSED = booleanPreferencesKey("install_banner_dismissed")
        val IS_RADIANS = booleanPreferencesKey("is_radians")
        val MEMORY_VALUE = doublePreferencesKey("memory_value")
        val CURRENCY_RATES_JSON = stringPreferencesKey("currency_rates_json")
        val CURRENCY_RATES_UPDATED = longPreferencesKey("currency_rates_updated")
    }

    val installBannerDismissed: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.INSTALL_BANNER_DISMISSED] ?: false
    }

    val isRadians: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_RADIANS] ?: false
    }

    val memoryValue: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[Keys.MEMORY_VALUE] ?: 0.0
    }

    val cachedCurrencyRates: Flow<Pair<String?, Long>> = context.dataStore.data.map { prefs ->
        prefs[Keys.CURRENCY_RATES_JSON] to (prefs[Keys.CURRENCY_RATES_UPDATED] ?: 0L)
    }

    suspend fun setInstallBannerDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.INSTALL_BANNER_DISMISSED] = dismissed }
    }

    suspend fun setRadians(radians: Boolean) {
        context.dataStore.edit { it[Keys.IS_RADIANS] = radians }
    }

    suspend fun setMemoryValue(value: Double) {
        context.dataStore.edit { it[Keys.MEMORY_VALUE] = value }
    }

    suspend fun saveCurrencyRates(json: String, timestamp: Long) {
        context.dataStore.edit {
            it[Keys.CURRENCY_RATES_JSON] = json
            it[Keys.CURRENCY_RATES_UPDATED] = timestamp
        }
    }
}
