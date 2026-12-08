package com.skar.worklog.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList

enum class AppLanguage(val tag: String) { SYSTEM(""), ENGLISH("en"), LITHUANIAN("lt") }

/**
 * The app's own language, independent of the phone's.
 *
 * Android 13+ stores it itself (it also shows under the system's per-app language settings).
 * Older versions keep it in a small preference that [wrap] applies to the activity's context;
 * it has to be read synchronously there, which is why it is not in the DataStore settings.
 */
object AppLocale {
    private const val PREFS = "app_locale"
    private const val KEY = "language"

    fun current(context: Context): AppLanguage {
        val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) "" else locales[0].language
        } else {
            prefs(context).getString(KEY, "").orEmpty()
        }
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    /** Switches the app to [language]; the activity is recreated in it. */
    fun set(activity: Activity, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // The system persists this and recreates the activity.
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                LocaleList.forLanguageTags(language.tag)
        } else {
            prefs(activity).edit().putString(KEY, language.tag).apply() // in-memory at once, so wrap() sees it
            activity.recreate()
        }
    }

    /** Before Android 13: [base] with the chosen language applied. Use in attachBaseContext. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = prefs(base).getString(KEY, "").orEmpty()
        if (tag.isEmpty()) return base
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList.forLanguageTags(tag))
        return base.createConfigurationContext(config)
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
