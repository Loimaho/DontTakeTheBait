package com.tsitson.hexlore.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) { SYSTEM("Как в системе"), DARK("Тёмная"), LIGHT("Светлая") }

/** Небольшие настройки приложения: текущая сессия, онбординг, тема. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("hexlore_prefs", Context.MODE_PRIVATE)

    private val _session = MutableStateFlow(sp.getLong(KEY_USER, -1L).takeIf { it > 0 })
    val session: StateFlow<Long?> = _session.asStateFlow()

    private val _theme = MutableStateFlow(
        runCatching { ThemeMode.valueOf(sp.getString(KEY_THEME, null) ?: "") }.getOrDefault(ThemeMode.DARK)
    )
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    var onboardingDone: Boolean
        get() = sp.getBoolean(KEY_ONBOARDING, false)
        set(v) = sp.edit().putBoolean(KEY_ONBOARDING, v).apply()

    fun setSession(userId: Long?) {
        sp.edit().putLong(KEY_USER, userId ?: -1L).apply()
        _session.value = userId
    }

    fun setTheme(mode: ThemeMode) {
        sp.edit().putString(KEY_THEME, mode.name).apply()
        _theme.value = mode
    }

    private companion object {
        const val KEY_USER = "current_user"
        const val KEY_THEME = "theme"
        const val KEY_ONBOARDING = "onboarding_done"
    }
}
