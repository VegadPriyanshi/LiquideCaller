
package com.liquidcaller.app

data class ThemeModel(
    val key: String,
    val name: String,
    val category: String,
    val wallpaperRes: Int = 0,
    val wallpaperUrl: String? = null,
    val thumbnailUrl: String? = null,
    val creator: String = "",
    val license: String = "",
    val licenseUrl: String = "",
    val sourceUrl: String = "",
    val attribution: String = "",

    // Custom Gallery Theme image path
    val customWallpaperPath: String? = null

) {
    val isOnline: Boolean
        get() = wallpaperUrl != null && wallpaperUrl != ""

    val isCustom: Boolean
        get() = !customWallpaperPath.isNullOrBlank()
}
