
package com.liquidcaller.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object CustomThemeStorage {

    private const val PREFS_NAME = "liquid_caller_custom_themes"
    private const val KEY_CUSTOM_THEMES = "custom_gallery_themes"

    const val CATEGORY_CUSTOM = "My Gallery"

    // Save a new custom gallery theme
    fun addTheme(
        context: Context,
        imagePath: String
    ): ThemeModel {

        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val themes = getThemes(context)

        val themeKey = "custom_${System.currentTimeMillis()}"

        val theme = ThemeModel(
            key = themeKey,
            name = "My Photo",
            category = CATEGORY_CUSTOM,
            wallpaperRes = 0,
            customWallpaperPath = imagePath
        )

        themes.add(theme)

        val jsonArray = JSONArray()

        for (item in themes) {

            val jsonObject = JSONObject().apply {
                put("key", item.key)
                put("name", item.name)
                put("category", item.category)
                put("imagePath", item.customWallpaperPath ?: "")
            }

            jsonArray.put(jsonObject)
        }

        prefs.edit()
            .putString(KEY_CUSTOM_THEMES, jsonArray.toString())
            .apply()

        return theme
    }

    // Get all saved custom themes
    fun getThemes(context: Context): ArrayList<ThemeModel> {

        val result = ArrayList<ThemeModel>()

        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val savedJson = prefs.getString(KEY_CUSTOM_THEMES, null)
            ?: return result

        try {

            val jsonArray = JSONArray(savedJson)

            for (i in 0 until jsonArray.length()) {

                val item = jsonArray.getJSONObject(i)

                val key = item.optString("key")
                val name = item.optString("name")
                val imagePath = item.optString("imagePath")

                if (key.isBlank() || imagePath.isBlank()) {
                    continue
                }

                result.add(
                    ThemeModel(
                        key = key,
                        name = name,
                        category = CATEGORY_CUSTOM,
                        wallpaperRes = 0,
                        customWallpaperPath = imagePath
                    )
                )
            }

        } catch (exception: Exception) {
            exception.printStackTrace()
        }

        return result
    }

    // Find a custom theme by its key
    fun getThemeByKey(
        context: Context,
        key: String
    ): ThemeModel? {

        return getThemes(context).firstOrNull {
            it.key == key
        }
    }
}
