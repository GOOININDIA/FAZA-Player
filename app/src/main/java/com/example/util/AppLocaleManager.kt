package com.example.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

enum class AppLanguage(
    val languageTag: String,
    val nativeLabel: String,
    val badgeLabel: String
) {
    SYSTEM("", "System Default", "Auto"),
    ENGLISH("en", "English", "EN"),
    HINDI("hi", "हिंदी", "हिं"),
    BENGALI("bn", "বাংলা", "বাং");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.trim()?.lowercase(Locale.US)?.substringBefore('-').orEmpty()
            return when (normalized) {
                "en" -> ENGLISH
                "hi" -> HINDI
                "bn" -> BENGALI
                else -> SYSTEM
            }
        }
    }
}

object AppLocaleManager {

    private const val PREFS_NAME = "faza_locale_prefs"
    private const val KEY_LANGUAGE_TAG = "app_language_tag"

    fun getSelectedLanguage(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val systemAppTag = runCatching {
                val manager = context.getSystemService(LocaleManager::class.java)
                val locales = manager?.applicationLocales
                if (locales == null || locales.isEmpty) "" else locales[0]?.toLanguageTag().orEmpty()
            }.getOrNull()
            if (systemAppTag != null) {
                val resolved = AppLanguage.fromTag(systemAppTag)
                persistTag(context, resolved.languageTag)
                return resolved
            }
        }
        val savedTag = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE_TAG, "")
            .orEmpty()
        return AppLanguage.fromTag(savedTag)
    }

    fun wrapContext(base: Context): Context {
        val selected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val systemTag = runCatching {
                val manager = base.getSystemService(LocaleManager::class.java)
                val locales = manager?.applicationLocales
                if (locales == null) null
                else if (locales.isEmpty) ""
                else locales[0]?.toLanguageTag().orEmpty()
            }.getOrNull()

            if (systemTag != null) {
                persistTag(base, AppLanguage.fromTag(systemTag).languageTag)
                AppLanguage.fromTag(systemTag)
            } else {
                AppLanguage.fromTag(
                    base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .getString(KEY_LANGUAGE_TAG, "")
                )
            }
        } else {
            AppLanguage.fromTag(
                base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_LANGUAGE_TAG, "")
            )
        }

        if (selected == AppLanguage.SYSTEM) {
            syncDefaultLocale(base)
            return base
        }

        val targetLocale = Locale.forLanguageTag(selected.languageTag)
        Locale.setDefault(targetLocale)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(targetLocale)
            setLocales(LocaleList(targetLocale))
            setLayoutDirection(targetLocale)
        }
        return base.createConfigurationContext(config)
    }

    fun syncDefaultLocale(context: Context) {
        val selected = getSelectedLanguage(context)
        val locale = if (selected == AppLanguage.SYSTEM) {
            val sysLocales = context.resources.configuration.locales
            if (!sysLocales.isEmpty) sysLocales[0] else Locale.getDefault()
        } else {
            Locale.forLanguageTag(selected.languageTag)
        }
        if (locale != null) {
            Locale.setDefault(locale)
        }
    }

    fun applyLanguage(
        context: Context,
        activity: Activity?,
        language: AppLanguage
    ) {
        val previous = getSelectedLanguage(context)
        persistTag(context, language.languageTag)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            if (manager != null) {
                val targetList = if (language == AppLanguage.SYSTEM) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(language.languageTag)
                }
                val currentFirst = if (manager.applicationLocales.isEmpty) {
                    ""
                } else {
                    manager.applicationLocales[0]?.language.orEmpty()
                }
                manager.applicationLocales = targetList
                if (language != AppLanguage.SYSTEM) {
                    Locale.setDefault(Locale.forLanguageTag(language.languageTag))
                }
                // If LocaleManager handles a genuine change, the OS automatically recreates the Activity.
                // If the tag did not change or we're switching between SYSTEM (currently EN) and ENGLISH,
                // avoid unnecessary recreation; otherwise ensure recreation if needed.
                if (currentFirst == language.languageTag && previous != language) {
                    syncDefaultLocale(context)
                }
                return
            }
        }

        // Android 7.0 – 12L (API 24 – 32) fallback
        updateLegacyResources(context.applicationContext, language)
        if (activity != null) {
            updateLegacyResources(activity, language)
            if (previous != language) {
                activity.recreate()
            }
        }
    }

    private fun persistTag(context: Context, tag: String) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE_TAG, tag)
                .apply()
        }
    }

    @Suppress("DEPRECATION")
    private fun updateLegacyResources(context: Context, language: AppLanguage) {
        val targetLocale = if (language == AppLanguage.SYSTEM) {
            android.content.res.Resources.getSystem().configuration.locales.let {
                if (!it.isEmpty) it[0] else Locale.getDefault()
            }
        } else {
            Locale.forLanguageTag(language.languageTag)
        }
        Locale.setDefault(targetLocale)
        val res = context.resources
        val config = Configuration(res.configuration)
        config.setLocale(targetLocale)
        config.setLocales(LocaleList(targetLocale))
        config.setLayoutDirection(targetLocale)
        res.updateConfiguration(config, res.displayMetrics)
    }
}
