package com.tsitson.hexlore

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
import com.tsitson.hexlore.data.ThemeMode
import com.tsitson.hexlore.ui.HexApp
import com.tsitson.hexlore.ui.HexViewModels
import com.tsitson.hexlore.ui.MainViewModel
import com.tsitson.hexlore.ui.feel.LocalFeel
import com.tsitson.hexlore.ui.theme.HexloreTheme

class MainActivity : ComponentActivity() {
    private val main: MainViewModel by viewModels { HexViewModels.Factory }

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
            HexloreTheme(theme) {
                CompositionLocalProvider(LocalFeel provides (application as HexloreApp).feel) {
                    HexApp(main)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShared(intent)
    }

    /** Текст, присланный через «Поделиться», сразу уходит на проверку. */
    private fun readShared(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let { main.shared.value = it }
        }
    }
}
