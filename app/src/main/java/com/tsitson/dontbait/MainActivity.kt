package com.tsitson.dontbait

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tsitson.dontbait.data.ThemeMode
import com.tsitson.dontbait.ui.AppRoot
import com.tsitson.dontbait.ui.BaitViewModels
import com.tsitson.dontbait.ui.MainViewModel
import com.tsitson.dontbait.ui.feel.LocalFeel
import com.tsitson.dontbait.ui.theme.BaitTheme

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_ROUTE = "route"
    }

    private val main: MainViewModel by viewModels { BaitViewModels.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readShared(intent)
        setContent {
            val theme by main.theme.collectAsStateWithLifecycle()
            val dark = when (theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            // Светлые иконки статус-бара на тёмной теме и наоборот.
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            BaitTheme(theme) {
                CompositionLocalProvider(LocalFeel provides (application as BaitApp).feel) {
                    AppRoot(main)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShared(intent)
    }

    /** Текст, присланный через «Поделиться», сразу уходит на проверку; ярлык открывает свой экран. */
    private fun readShared(intent: Intent?) {
        intent?.getStringExtra(EXTRA_ROUTE)?.let { main.jump.value = it }
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let { main.shared.value = it }
        }
    }
}
