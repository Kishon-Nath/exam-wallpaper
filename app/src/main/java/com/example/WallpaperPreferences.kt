package com.example

import android.content.Context
import android.content.SharedPreferences

/**
 * SharedPreferences wrapper using the exact preference file and keys
 * ("exam_wallpaper_prefs", "deadline_mode", "lockscreen_padding").
 */
object WallpaperPreferences {
    const val PREFS_NAME = "exam_wallpaper_prefs"
    const val KEY_DEADLINE_MODE = "deadline_mode"
    const val KEY_LOCKSCREEN_PADDING = "lockscreen_padding"

    fun getPrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDeadlineMode(prefs: SharedPreferences): DeadlineMode =
        DeadlineMode.fromPrefValue(prefs.getString(KEY_DEADLINE_MODE, DeadlineMode.END_OF_DEC_31.prefValue))

    fun getDeadlineMode(context: Context): DeadlineMode =
        getDeadlineMode(getPrefs(context))

    fun setDeadlineMode(context: Context, mode: DeadlineMode) {
        getPrefs(context).edit()
            .putString(KEY_DEADLINE_MODE, mode.prefValue)
            .apply()
    }

    fun toggleDeadlineMode(context: Context): DeadlineMode {
        val current = getDeadlineMode(context)
        val next = if (current == DeadlineMode.END_OF_DEC_31) {
            DeadlineMode.START_OF_DEC_31
        } else {
            DeadlineMode.END_OF_DEC_31
        }
        setDeadlineMode(context, next)
        return next
    }

    fun isLockscreenPaddingEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_LOCKSCREEN_PADDING, true)

    fun isLockscreenPaddingEnabled(context: Context): Boolean =
        isLockscreenPaddingEnabled(getPrefs(context))

    fun setLockscreenPadding(context: Context, enabled: Boolean) {
        getPrefs(context).edit()
            .putBoolean(KEY_LOCKSCREEN_PADDING, enabled)
            .apply()
    }

    fun toggleLockscreenPadding(context: Context): Boolean {
        val next = !isLockscreenPaddingEnabled(context)
        setLockscreenPadding(context, next)
        return next
    }
}
