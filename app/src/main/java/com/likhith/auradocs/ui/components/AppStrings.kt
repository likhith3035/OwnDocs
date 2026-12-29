package com.likhith.auradocs.ui.components

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Provides **zero-blink instant in-place localized Resources** without destroying/recreating
 * `MainActivity` or risking any `LocalContext as Activity` cast crash.
 */
val LocalAppResources = staticCompositionLocalOf<Resources?> { null }

@Composable
fun rememberLocalizedResources(languageTag: String): Resources {
    val context = LocalContext.current
    return remember(languageTag, context) {
        if (languageTag == "system" || languageTag.isBlank()) {
            context.resources
        } else {
            val locale = Locale.forLanguageTag(languageTag)
            val cfg = Configuration(context.resources.configuration).apply {
                setLocale(locale)
            }
            context.createConfigurationContext(cfg).resources
        }
    }
}

@Composable
fun appText(@StringRes id: Int): String {
    val res = LocalAppResources.current ?: LocalContext.current.resources
    return res.getString(id)
}
