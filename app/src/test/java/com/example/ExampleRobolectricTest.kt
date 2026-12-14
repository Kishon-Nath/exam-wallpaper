package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Exam Countdown", appName)
    }

    @Test
    fun `wallpaper preferences defaults and toggles persist correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WallpaperPreferences.getPrefs(context).edit().clear().commit()

        assertEquals(DeadlineMode.END_OF_DEC_31, WallpaperPreferences.getDeadlineMode(context))
        assertTrue(WallpaperPreferences.isLockscreenPaddingEnabled(context))

        assertEquals(DeadlineMode.START_OF_DEC_31, WallpaperPreferences.toggleDeadlineMode(context))
        assertEquals(DeadlineMode.START_OF_DEC_31, WallpaperPreferences.getDeadlineMode(context))

        assertFalse(WallpaperPreferences.toggleLockscreenPadding(context))
        assertFalse(WallpaperPreferences.isLockscreenPaddingEnabled(context))
    }
}
