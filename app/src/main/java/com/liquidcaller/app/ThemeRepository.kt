
package com.liquidcaller.app

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.ArrayList
import java.util.concurrent.Executors

object ThemeRepository {

    const val CATEGORY_ALL = "All"
    const val CATEGORY_LOVE = "Love"
    const val CATEGORY_NEON = "Neon"
    const val CATEGORY_NATURE = "Nature"
    const val CATEGORY_MINIMAL = "Minimal"

    private const val PREFS_NAME = "liquid_caller_theme_cache"
    private const val CACHE_KEY = "online_themes_json"

    private val localThemes: List<ThemeModel> = ArrayList<ThemeModel>().apply {

        add(ThemeModel("love", "Love Magic", CATEGORY_LOVE, R.drawable.wallpaper_love_magic))
        add(ThemeModel("romantic_hearts", "Romantic Hearts", CATEGORY_LOVE, R.drawable.wallpaper_romantic_hearts))
        add(ThemeModel("pink_romance", "Pink Romance", CATEGORY_LOVE, R.drawable.wallpaper_pink_romance))

        add(ThemeModel("purple", "Purple Dream", CATEGORY_NEON, R.drawable.wallpaper_purple_neon))
        add(ThemeModel("cyber_neon", "Cyber Neon", CATEGORY_NEON, R.drawable.wallpaper_cyber_neon))
        add(ThemeModel("electric_blue", "Electric Blue", CATEGORY_NEON, R.drawable.wallpaper_electric_blue))

        add(ThemeModel("ocean", "Ocean Glow", CATEGORY_NATURE, R.drawable.wallpaper_ocean_glow))
        add(ThemeModel("nature", "Nature Aura", CATEGORY_NATURE, R.drawable.wallpaper_nature_aura))
        add(ThemeModel("forest_dream", "Forest Dream", CATEGORY_NATURE, R.drawable.wallpaper_forest_dream))

        add(ThemeModel("minimal_black", "Minimal Black", CATEGORY_MINIMAL, R.drawable.wallpaper_minimal_black))
        add(ThemeModel("luxury_gold", "Luxury Gold", CATEGORY_MINIMAL, R.drawable.wallpaper_luxury_gold))
        add(ThemeModel("soft_elegance", "Soft Elegance", CATEGORY_MINIMAL, R.drawable.wallpaper_soft_elegance))
    }

    val themes: List<ThemeModel>
        get() = localThemes

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val onlineThemes = ArrayList<ThemeModel>()
    private val onlineThemesLock = Any()

    private var appContext: Context? = null

    // ---------------- INITIALIZE CACHE ----------------

    fun initialize(context: Context) {

        if (appContext != null) return

        appContext = context.applicationContext

        loadCachedThemes()
    }

    // ---------------- LOAD SAVED CACHE ----------------

    private fun loadCachedThemes() {

        val context = appContext ?: return

        try {

            val prefs = context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            )

            val savedJson = prefs.getString(CACHE_KEY, null)
                ?: return

            val jsonArray = JSONArray(savedJson)
            val cachedThemes = ArrayList<ThemeModel>()

            for (i in 0 until jsonArray.length()) {

                val item = jsonArray.getJSONObject(i)

                val key = item.optString("key")
                val name = item.optString("name")
                val category = item.optString("category")
                val wallpaperUrl = item.optString("wallpaperUrl")
                val thumbnailUrl = item.optString("thumbnailUrl")

                if (
                    key.isBlank() ||
                    name.isBlank() ||
                    category.isBlank() ||
                    wallpaperUrl.isBlank()
                ) {
                    continue
                }

                cachedThemes.add(
                    ThemeModel(
                        key = key,
                        name = name,
                        category = category,
                        wallpaperRes = 0,
                        wallpaperUrl = wallpaperUrl,
                        thumbnailUrl = thumbnailUrl.takeIf { it.isNotBlank() },
                        creator = item.optString("creator"),
                        license = item.optString("license"),
                        licenseUrl = item.optString("licenseUrl"),
                        sourceUrl = item.optString("sourceUrl"),
                        attribution = item.optString("attribution")
                    )
                )
            }

            synchronized(onlineThemesLock) {
                onlineThemes.clear()
                onlineThemes.addAll(cachedThemes)
            }

            android.util.Log.d(
                "LiquidThemeCache",
                "Restored ${cachedThemes.size} cached themes"
            )

        } catch (exception: Exception) {

            android.util.Log.e(
                "LiquidThemeCache",
                "Unable to restore theme cache",
                exception
            )
        }
    }

    // ---------------- SAVE CACHE ----------------

    private fun saveCachedThemes() {

        val context = appContext ?: return

        try {

            val jsonArray = JSONArray()

            synchronized(onlineThemesLock) {

                for (theme in onlineThemes) {

                    val item = JSONObject().apply {

                        put("key", theme.key)
                        put("name", theme.name)
                        put("category", theme.category)
                        put("wallpaperUrl", theme.wallpaperUrl ?: "")
                        put("thumbnailUrl", theme.thumbnailUrl ?: "")
                        put("creator", theme.creator)
                        put("license", theme.license)
                        put("licenseUrl", theme.licenseUrl)
                        put("sourceUrl", theme.sourceUrl)
                        put("attribution", theme.attribution)
                    }

                    jsonArray.put(item)
                }
            }

            context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
            ).edit()
                .putString(CACHE_KEY, jsonArray.toString())
                .apply()

            android.util.Log.d(
                "LiquidThemeCache",
                "Saved ${jsonArray.length()} themes to cache"
            )

        } catch (exception: Exception) {

            android.util.Log.e(
                "LiquidThemeCache",
                "Unable to save theme cache",
                exception
            )
        }
    }

    // ---------------- LOCAL THEMES ----------------

    fun getThemesByCategory(category: String): List<ThemeModel> {

        val result = ArrayList<ThemeModel>()

        for (theme in localThemes) {

            if (category == CATEGORY_ALL || theme.category == category) {
                result.add(theme)
            }
        }

        return result
    }

    // ---------------- GET CACHED ONLINE THEMES ----------------

    fun getCachedOnlineThemes(category: String): List<ThemeModel> {

        synchronized(onlineThemesLock) {

            return onlineThemes.filter { theme ->
                category == CATEGORY_ALL || theme.category == category
            }
        }
    }

    // ---------------- GET THEME BY KEY ----------------


    fun getThemeByKey(key: String): ThemeModel? {

        // Check local themes
        for (theme in localThemes) {
            if (theme.key == key) {
                return theme
            }
        }

        // Check online themes
        synchronized(onlineThemesLock) {
            for (theme in onlineThemes) {
                if (theme.key == key) {
                    return theme
                }
            }
        }

        // Check custom gallery themes
        val context = appContext
        if (context != null) {
            return CustomThemeStorage.getThemeByKey(context, key)
        }

        return null
    }


    // ---------------- GET ALL THEMES ----------------


    fun getAllAvailableThemes(): List<ThemeModel> {

        val result = ArrayList<ThemeModel>()

        // Add local themes
        result.addAll(localThemes)

        // Add online themes
        synchronized(onlineThemesLock) {
            result.addAll(onlineThemes)
        }

        // Add custom gallery themes
        val context = appContext
        if (context != null) {
            result.addAll(CustomThemeStorage.getThemes(context))
        }

        return result
    }


    // ---------------- SEARCH QUERY ----------------

    private fun getSearchQuery(category: String): String {

        return when (category) {
            CATEGORY_LOVE -> "love wallpaper"
            CATEGORY_NEON -> "neon wallpaper"
            CATEGORY_NATURE -> "nature wallpaper"
            CATEGORY_MINIMAL -> "minimal wallpaper"
            else -> "wallpaper"
        }
    }

    // ---------------- FETCH ONLINE THEMES ----------------

    fun fetchOnlineThemes(
        category: String,
        callback: (List<ThemeModel>, String?) -> Unit
    ) {

        executor.execute {

            var connection: HttpURLConnection? = null

            try {

                val query = URLEncoder.encode(
                    getSearchQuery(category),
                    "UTF-8"
                )

                val apiUrl = URL(
                    "https://api.openverse.org/v1/images/" +
                            "?q=$query" +
                            "&license_type=commercial" +
                            "&mature=false" +
                            "&page_size=20" +
                            "&page=1"
                )

                connection = apiUrl.openConnection() as HttpURLConnection

                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 20000

                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "LiquidCaller/1.0")

                val responseCode = connection.responseCode

                if (responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("Server response: $responseCode")
                }

                val input = connection.inputStream
                val reader = java.io.InputStreamReader(input, "UTF-8")
                val responseBuilder = StringBuilder()

                val buffer = CharArray(4096)

                while (true) {

                    val count = reader.read(buffer)

                    if (count == -1) break

                    responseBuilder.append(buffer, 0, count)
                }

                reader.close()
                input.close()

                val jsonObject = JSONObject(responseBuilder.toString())
                val results = jsonObject.getJSONArray("results")

                val fetchedThemes = ArrayList<ThemeModel>()

                for (i in 0 until results.length()) {

                    val item = results.getJSONObject(i)

                    val id = item.optString("id")
                    val title = item.optString("title")
                    val imageUrl = item.optString("url")
                    val thumbnail = item.optString("thumbnail")

                    if (id.isBlank() || imageUrl.isBlank()) {
                        continue
                    }

                    val themeName = if (title.isBlank()) {
                        "Online Wallpaper ${i + 1}"
                    } else {
                        title
                    }

                    fetchedThemes.add(
                        ThemeModel(
                            key = "openverse_$id",
                            name = themeName,
                            category = category,
                            wallpaperRes = 0,
                            wallpaperUrl = imageUrl,
                            thumbnailUrl = thumbnail.takeIf { it.isNotBlank() },
                            creator = item.optString("creator"),
                            license = item.optString("license"),
                            licenseUrl = item.optString("license_url"),
                            sourceUrl = item.optString("foreign_landing_url"),
                            attribution = item.optString("attribution")
                        )
                    )
                }

                synchronized(onlineThemesLock) {

                    val iterator = onlineThemes.iterator()

                    while (iterator.hasNext()) {

                        if (iterator.next().category == category) {
                            iterator.remove()
                        }
                    }

                    onlineThemes.addAll(fetchedThemes)
                }

                // Save newly fetched themes permanently.
                saveCachedThemes()

                mainHandler.post {
                    callback(fetchedThemes, null)
                }

            } catch (exception: Exception) {

                exception.printStackTrace()

                mainHandler.post {

                    callback(
                        emptyList(),
                        exception.message ?: "Unable to load online wallpapers."
                    )
                }

            } finally {

                connection?.disconnect()
            }
        }
    }
}
