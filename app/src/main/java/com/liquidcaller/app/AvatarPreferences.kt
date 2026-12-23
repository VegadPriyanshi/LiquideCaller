package com.liquidcaller.app

import android.content.Context

object AvatarPreferences {

    private const val PREF_NAME = "liquid_caller_avatars"

    fun saveAvatar(
        context: Context,
        contactId: String,
        avatarResId: Int
    ) {
        context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putInt("avatar_$contactId", avatarResId)
            .remove("gallery_avatar_$contactId")
            .apply()
    }

    fun getAvatar(
        context: Context,
        contactId: String
    ): Int {
        return context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        ).getInt("avatar_$contactId", 0)
    }

    fun saveGalleryAvatar(
        context: Context,
        contactId: String,
        imageUri: String
    ) {
        context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString("gallery_avatar_$contactId", imageUri)
            .putInt("avatar_$contactId", 0)
            .apply()
    }

    fun getGalleryAvatar(
        context: Context,
        contactId: String
    ): String? {
        return context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        ).getString("gallery_avatar_$contactId", null)
    }
}