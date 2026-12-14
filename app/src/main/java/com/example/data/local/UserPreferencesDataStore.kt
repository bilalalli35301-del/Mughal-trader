package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bilal_trader_prefs")

data class UserSettings(
    val activeUserId: String? = null,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val defaultRiskPercent: Double = 1.0,
    val maxDailyLossPercent: Double = 3.0,
    val notifySignals: Boolean = true,
    val notifyMarketMoves: Boolean = true,
    val notifySlTp: Boolean = true,
    val notifyRiskWarnings: Boolean = true
)

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val LANGUAGE = stringPreferencesKey("language")
        val DEFAULT_RISK_PCT = doublePreferencesKey("default_risk_pct")
        val MAX_DAILY_LOSS_PCT = doublePreferencesKey("max_daily_loss_pct")
        val NOTIFY_SIGNALS = booleanPreferencesKey("notify_signals")
        val NOTIFY_MARKET_MOVES = booleanPreferencesKey("notify_market_moves")
        val NOTIFY_SL_TP = booleanPreferencesKey("notify_sl_tp")
        val NOTIFY_RISK = booleanPreferencesKey("notify_risk")

        fun demoBalanceKey(userId: String) = doublePreferencesKey("demo_balance_$userId")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            activeUserId = prefs[Keys.ACTIVE_USER_ID],
            language = if (prefs[Keys.LANGUAGE] == AppLanguage.URDU.name) {
                AppLanguage.URDU
            } else {
                AppLanguage.ENGLISH
            },
            defaultRiskPercent = prefs[Keys.DEFAULT_RISK_PCT] ?: 1.0,
            maxDailyLossPercent = prefs[Keys.MAX_DAILY_LOSS_PCT] ?: 3.0,
            notifySignals = prefs[Keys.NOTIFY_SIGNALS] ?: true,
            notifyMarketMoves = prefs[Keys.NOTIFY_MARKET_MOVES] ?: true,
            notifySlTp = prefs[Keys.NOTIFY_SL_TP] ?: true,
            notifyRiskWarnings = prefs[Keys.NOTIFY_RISK] ?: true
        )
    }

    fun observeDemoBalance(userId: String): Flow<Double> =
        context.dataStore.data.map { prefs ->
            prefs[Keys.demoBalanceKey(userId)] ?: DEFAULT_DEMO_BALANCE
        }

    suspend fun setActiveUserId(userId: String?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.ACTIVE_USER_ID)
            else prefs[Keys.ACTIVE_USER_ID] = userId
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.name
        }
    }

    suspend fun updateRiskSettings(defaultRiskPct: Double, maxDailyLossPct: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_RISK_PCT] = defaultRiskPct.coerceIn(0.25, 10.0)
            prefs[Keys.MAX_DAILY_LOSS_PCT] = maxDailyLossPct.coerceIn(1.0, 20.0)
        }
    }

    suspend fun updateNotificationToggles(
        signals: Boolean,
        marketMoves: Boolean,
        slTp: Boolean,
        riskWarnings: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_SIGNALS] = signals
            prefs[Keys.NOTIFY_MARKET_MOVES] = marketMoves
            prefs[Keys.NOTIFY_SL_TP] = slTp
            prefs[Keys.NOTIFY_RISK] = riskWarnings
        }
    }

    suspend fun setDemoBalance(userId: String, balance: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.demoBalanceKey(userId)] = balance.coerceAtLeast(0.0)
        }
    }

    suspend fun clearUserDemoBalance(userId: String) {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.demoBalanceKey(userId))
        }
    }

    companion object {
        const val DEFAULT_DEMO_BALANCE = 10_000.0
    }
}
