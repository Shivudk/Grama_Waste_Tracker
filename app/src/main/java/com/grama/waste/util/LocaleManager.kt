package com.grama.waste.util

import android.content.Context
import androidx.annotation.StringRes
import java.util.Locale

object LocaleManager {
    fun text(context: Context, language: String, @StringRes id: Int, vararg args: Any): String {
        val locale = Locale(if (language == "kn") "kn" else "en")
        val config = context.resources.configuration
        val localized = android.content.res.Configuration(config).apply {
            setLocale(locale)
        }
        return context.createConfigurationContext(localized).getString(id, *args)
    }
}
