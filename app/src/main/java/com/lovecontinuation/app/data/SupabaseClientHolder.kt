package com.lovecontinuation.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lovecontinuation.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lc_settings")

object SupabaseClientHolder {
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL.ifEmpty { "https://placeholder.supabase.co" },
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY.ifEmpty { "placeholder-anon-key" }
        ) {
            install(Auth) {
                flowType = FlowType.PKCE
                scheme = "lovecontinuation"
                host = "login-callback"
            }
            install(Postgrest)
            install(Realtime)
            install(Storage)
        }
    }
}

object SettingsRepository {
    private val THEME_KEY = stringPreferencesKey("theme")
    private val FCM_TOKEN_KEY = stringPreferencesKey("fcm_token")

    fun themeFlow(context: Context): Flow<ThemeMode> =
        context.dataStore.data.map { prefs ->
            when (prefs[THEME_KEY]) {
                "light" -> ThemeMode.LIGHT
                "dark" -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
        }

    suspend fun setTheme(context: Context, mode: ThemeMode) {
        context.dataStore.edit { it[THEME_KEY] = mode.name.lowercase() }
    }

    suspend fun setFcmToken(context: Context, token: String) {
        context.dataStore.edit { it[FCM_TOKEN_KEY] = token }
    }

    fun fcmTokenFlow(context: Context): Flow<String?> =
        context.dataStore.data.map { it[FCM_TOKEN_KEY] }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }
