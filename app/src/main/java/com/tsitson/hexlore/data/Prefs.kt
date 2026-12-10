package com.tsitson.hexlore.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) { LIGHT("Дневная смена"), DARK("Ночная смена"), SYSTEM("Как в системе") }

/** Небольшие настройки приложения: текущая сессия, онбординг, тема, звук и вибрация. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("hexlore_prefs", Context.MODE_PRIVATE)

    private val _session = MutableStateFlow(sp.getLong(KEY_USER, -1L).takeIf { it > 0 })
    val session: StateFlow<Long?> = _session.asStateFlow()

    private val _theme = MutableStateFlow(
        runCatching { ThemeMode.valueOf(sp.getString(KEY_THEME, null) ?: "") }.getOrDefault(ThemeMode.LIGHT)
    )
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    var onboardingDone: Boolean
        get() = sp.getBoolean(KEY_ONBOARDING, false)
        set(v) = sp.edit().putBoolean(KEY_ONBOARDING, v).apply()

    var sound: Boolean
        get() = sp.getBoolean(KEY_SOUND, true)
        set(v) = sp.edit().putBoolean(KEY_SOUND, v).apply()

    var haptics: Boolean
        get() = sp.getBoolean(KEY_HAPTICS, true)
        set(v) = sp.edit().putBoolean(KEY_HAPTICS, v).apply()

    /** Разрешено ли обращаться к ИИ (пользователь может выключить и играть только по сценариям). */
    var aiEnabled: Boolean
        get() = sp.getBoolean(KEY_AI, true)
        set(v) = sp.edit().putBoolean(KEY_AI, v).apply()

    fun rushBest(userId: Long): Int = sp.getInt("rush_best_$userId", 0)
    fun setRushBest(userId: Long, score: Int) = sp.edit().putInt("rush_best_$userId", score).apply()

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
        const val KEY_ONBOARDING = "onboarding_done_v2"
        const val KEY_SOUND = "sound"
        const val KEY_HAPTICS = "haptics"
        const val KEY_AI = "ai"
    }
}
