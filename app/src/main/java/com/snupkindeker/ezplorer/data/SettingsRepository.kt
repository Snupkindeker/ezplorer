package com.snupkindeker.ezplorer.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("ezplorer_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setAccentColor(argb: Long) {
        prefs.edit().putLong(KEY_ACCENT, argb).apply()
        _settings.value = _settings.value.copy(accentColor = argb)
    }

    fun saveCategories(categories: List<OverviewCategory>) {
        prefs.edit().putString(KEY_CATEGORIES, serializeCategories(categories)).apply()
        _settings.value = _settings.value.copy(categories = categories)
    }

    fun resetCategories() {
        saveCategories(DEFAULT_CATEGORIES)
    }

    private fun load(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        val themeMode = runCatching { ThemeMode.valueOf(themeName!!) }
            .getOrDefault(ThemeMode.SYSTEM)

        val accent = prefs.getLong(KEY_ACCENT, DEFAULT_ACCENTS.first().argb)
        val categoriesJson = prefs.getString(KEY_CATEGORIES, null)
        val categories = if (categoriesJson != null) {
            runCatching { parseCategories(categoriesJson) }
                .getOrDefault(DEFAULT_CATEGORIES)
        } else {
            DEFAULT_CATEGORIES
        }

        return AppSettings(
            themeMode = themeMode,
            accentColor = accent,
            categories = categories
        )
    }

    private fun serializeCategories(list: List<OverviewCategory>): String {
        val array = JSONArray()
        list.forEach { c ->
            val obj = JSONObject()
            obj.put("id", c.id)
            obj.put("title", c.title)
            obj.put("iconKey", c.iconKey)
            obj.put("isBuiltin", c.isBuiltin)
            obj.put("extensions", JSONArray(c.extensions))
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseCategories(json: String): List<OverviewCategory> {
        val array = JSONArray(json)
        val result = mutableListOf<OverviewCategory>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val extsArr = obj.optJSONArray("extensions")
            val exts = mutableListOf<String>()
            if (extsArr != null) {
                for (j in 0 until extsArr.length()) {
                    exts.add(extsArr.getString(j))
                }
            }
            result.add(
                OverviewCategory(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    iconKey = obj.optString("iconKey", "folder"),
                    extensions = exts,
                    isBuiltin = obj.optBoolean("isBuiltin", false)
                )
            )
        }
        return result
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_ACCENT = "accent_color"
        private const val KEY_CATEGORIES = "overview_categories"
    }
}