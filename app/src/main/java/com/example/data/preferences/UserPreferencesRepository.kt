package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.amarDokanPrefs: DataStore<Preferences> by preferencesDataStore(
    name = "amar_dokan_preferences"
)

data class UserSettings(
    val darkMode: Boolean = false,
    val orderAlertsEnabled: Boolean = true,
    val promoAlertsEnabled: Boolean = true,
    val savedPhone: String = "",
    val savedAddress: String = ""
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ORDER_ALERTS = booleanPreferencesKey("order_alerts")
        val PROMO_ALERTS = booleanPreferencesKey("promo_alerts")
        val SAVED_PHONE = stringPreferencesKey("saved_phone")
        val SAVED_ADDRESS = stringPreferencesKey("saved_address")
    }

    val settingsFlow: Flow<UserSettings> = context.amarDokanPrefs.data.map { prefs ->
        UserSettings(
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            orderAlertsEnabled = prefs[Keys.ORDER_ALERTS] ?: true,
            promoAlertsEnabled = prefs[Keys.PROMO_ALERTS] ?: true,
            savedPhone = prefs[Keys.SAVED_PHONE] ?: "",
            savedAddress = prefs[Keys.SAVED_ADDRESS] ?: ""
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.amarDokanPrefs.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setOrderAlertsEnabled(enabled: Boolean) {
        context.amarDokanPrefs.edit { it[Keys.ORDER_ALERTS] = enabled }
    }

    suspend fun setPromoAlertsEnabled(enabled: Boolean) {
        context.amarDokanPrefs.edit { it[Keys.PROMO_ALERTS] = enabled }
    }

    suspend fun saveDeliveryInfo(phone: String, address: String) {
        context.amarDokanPrefs.edit {
            it[Keys.SAVED_PHONE] = phone
            it[Keys.SAVED_ADDRESS] = address
        }
    }
}
