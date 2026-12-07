package ru.tomas.ncadmin

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ru.tomas.ncadmin.ui.nav.NcAdminNavHost
import ru.tomas.ncadmin.ui.theme.LocalThemeState
import ru.tomas.ncadmin.ui.theme.NcAdminTheme
import ru.tomas.ncadmin.ui.theme.ThemeMode
import ru.tomas.ncadmin.ui.theme.ThemeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        LaunchOptions.read(intent, (application as NcAdminApp).container)
        val forced = LaunchOptions.theme?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
        val saved = forced
            ?: runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM)
        setContent {
            var mode by remember { mutableStateOf(saved) }
            val systemDark = isSystemInDarkTheme()
            val dark = when (mode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            LaunchedEffect(dark) {
                val t = Color.TRANSPARENT
                val style = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val themeState = ThemeState(mode, dark) { m ->
                mode = m
                prefs.edit().putString("theme", m.name).apply()
            }
            NcAdminTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalThemeState provides themeState) {
                    NcAdminNavHost()
                }
            }
        }
    }
}
