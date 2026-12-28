package kz.technoyurta.jarvishome

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object AppLocale {
    private const val PREFERENCES = "jarvis_home_settings"
    private const val LANGUAGE_KEY = "language"
    private const val DEFAULT_LANGUAGE = "ru"

    fun getLanguage(context: Context): String {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(LANGUAGE_KEY, DEFAULT_LANGUAGE)
            ?.takeIf { it == "ru" || it == "kk" }
            ?: DEFAULT_LANGUAGE
    }

    fun setLanguage(context: Context, language: String) {
        if (language != "ru" && language != "kk") return
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(LANGUAGE_KEY, language)
            .apply()
    }

    fun wrap(context: Context): Context {
        val locale = Locale.forLanguageTag(getLanguage(context))
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }
}
