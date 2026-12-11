package com.frank.intervaltimer.model

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/** App language choice. [tag] is a BCP 47 tag; empty means "follow the system". */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    CHINESE_TRADITIONAL("zh-TW");

    companion object {
        fun fromTag(tag: String?): AppLanguage = entries.firstOrNull { it.tag == tag } ?: SYSTEM
    }
}

/** App-wide settings (not per timer), kept in SharedPreferences. */
object AppSettings {

    private const val PREFS = "app-settings"
    private const val KEY_SOUND_PACK = "sound_pack"
    private const val KEY_LANGUAGE = "language"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun soundPack(context: Context): SoundPack =
        SoundPack.fromId(prefs(context).getString(KEY_SOUND_PACK, null))

    fun setSoundPack(context: Context, pack: SoundPack) {
        prefs(context).edit().putString(KEY_SOUND_PACK, pack.id).apply()
    }

    fun language(context: Context): AppLanguage =
        AppLanguage.fromTag(prefs(context).getString(KEY_LANGUAGE, ""))

    fun setLanguage(context: Context, language: AppLanguage) {
        prefs(context).edit().putString(KEY_LANGUAGE, language.tag).apply()
    }
}

/**
 * Returns a context whose resources use the language picked in settings.
 * Call from attachBaseContext() of the Activity and the Service; with "follow the
 * system" it returns the context unchanged.
 */
fun Context.withAppLanguage(): Context {
    val tag = AppSettings.language(this).tag
    if (tag.isEmpty()) return this
    val config = Configuration(resources.configuration)
    config.setLocales(LocaleList(Locale.forLanguageTag(tag)))
    return createConfigurationContext(config)
}
