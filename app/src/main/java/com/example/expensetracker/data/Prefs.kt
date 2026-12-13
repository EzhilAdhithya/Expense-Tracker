package com.example.expensetracker.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("settings")

data class Settings(
    val onboarded: Boolean = false,
    val theme: Int = 0,              // 0 system, 1 light, 2 dark
    val reminderOn: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val activeWs: String = "default",
    val hideBalance: Boolean = false,
    val lastSync: Long = 0L,
    val syncError: Boolean = false,
)

class Prefs(private val ctx: Context) {
    private val kOnboarded = booleanPreferencesKey("onboarded")
    private val kTheme = intPreferencesKey("theme")
    private val kRemind = booleanPreferencesKey("reminder_on")
    private val kHour = intPreferencesKey("reminder_hour")
    private val kMinute = intPreferencesKey("reminder_minute")
    private val kActive = stringPreferencesKey("active_ws")
    private val kHide = booleanPreferencesKey("hide_balance")
    private val kSync = longPreferencesKey("last_sync")
    private val kSyncErr = booleanPreferencesKey("sync_error")
    private val kSeeded = booleanPreferencesKey("seeded")

    val flow: Flow<Settings> = ctx.store.data.map {
        Settings(
            onboarded = it[kOnboarded] ?: false,
            theme = it[kTheme] ?: 0,
            reminderOn = it[kRemind] ?: false,
            reminderHour = it[kHour] ?: 21,
            reminderMinute = it[kMinute] ?: 0,
            activeWs = it[kActive] ?: "default",
            hideBalance = it[kHide] ?: false,
            lastSync = it[kSync] ?: 0L,
            syncError = it[kSyncErr] ?: false,
        )
    }

    suspend fun setOnboarded() = ctx.store.edit { it[kOnboarded] = true }
    suspend fun setTheme(v: Int) = ctx.store.edit { it[kTheme] = v }
    suspend fun setReminder(on: Boolean, hour: Int, minute: Int) = ctx.store.edit { it[kRemind] = on; it[kHour] = hour; it[kMinute] = minute }
    suspend fun setActiveWs(id: String) = ctx.store.edit { it[kActive] = id }
    suspend fun setHide(v: Boolean) = ctx.store.edit { it[kHide] = v }
    suspend fun setSync(time: Long, error: Boolean) = ctx.store.edit {
        if (!error) it[kSync] = time
        it[kSyncErr] = error
    }
    suspend fun seeded(): Boolean {
        var done = false
        ctx.store.edit { done = it[kSeeded] ?: false; it[kSeeded] = true }
        return done
    }
}
