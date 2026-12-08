package com.skar.worklog

import android.content.Context
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skar.worklog.settings.AppLocale
import com.skar.worklog.settings.AppSettings
import com.skar.worklog.settings.DurationUnits
import com.skar.worklog.settings.Formatters
import com.skar.worklog.settings.ThemeMode
import com.skar.worklog.ui.WorklogNavHost
import com.skar.worklog.ui.common.LocalFormatters
import com.skar.worklog.ui.theme.WorklogTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as WorklogApp).container

        setContent {
            // Null until DataStore delivers the first value (a few ms); the window
            // background is shown meanwhile, so the theme never flashes.
            val settings: AppSettings? by container.settings.settings
                .collectAsStateWithLifecycle(initialValue = null)
            settings?.let { s -> AppContent(s) }
        }
    }

    @androidx.compose.runtime.Composable
    private fun AppContent(settings: AppSettings) {
        val dark = when (settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        DisposableEffect(dark) {
            val transparent = Color.Transparent.toArgb()
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.auto(transparent, transparent) { dark },
                navigationBarStyle = SystemBarStyle.auto(transparent, transparent) { dark },
            )
            onDispose {}
        }
        val configuration = LocalConfiguration.current
        val locale = configuration.locales[0]
        val formatters = remember(settings, locale, configuration) {
            val units = DurationUnits(
                underMinute = getString(R.string.duration_under_minute),
                minutes = getString(R.string.duration_minutes),
                hours = getString(R.string.duration_hours),
                hoursMinutes = getString(R.string.duration_hours_minutes),
            )
            Formatters(settings, DateFormat.is24HourFormat(this), locale, units = units)
        }
        WorklogTheme(darkTheme = dark, dynamicColor = settings.dynamicColor) {
            CompositionLocalProvider(LocalFormatters provides formatters) {
                WorklogNavHost(settings)
            }
        }
    }
}
