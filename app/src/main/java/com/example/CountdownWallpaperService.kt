package com.example

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * Native Android WallpaperService rendering the brutal pure-AMOLED black exam countdown
 * strictly synced to System.currentTimeMillis().
 *
 * Battery safety:
 * - Immediately stops the 1-second tick loop whenever onVisibilityChanged(false) fires.
 * - Immediately resyncs to System.currentTimeMillis() and resumes 1-second ticking on onVisibilityChanged(true).
 * - Listens to exam_wallpaper_prefs via OnSharedPreferenceChangeListener for instant live updates.
 */
class CountdownWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = CountdownWallpaperEngine()

    inner class CountdownWallpaperEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {

        private val handler = Handler(Looper.getMainLooper())
        private lateinit var prefs: SharedPreferences
        private lateinit var renderer: CountdownWallpaperRenderer

        private var isSurfaceVisible = false
        private var surfaceWidth = 0
        private var surfaceHeight = 0

        @Volatile
        private var deadlineMode: DeadlineMode = DeadlineMode.END_OF_DEC_31

        @Volatile
        private var lockscreenPadding: Boolean = true

        private val tickRunnable = object : Runnable {
            override fun run() {
                if (!isSurfaceVisible) return
                drawFrame()
                scheduleNextTick()
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            prefs = WallpaperPreferences.getPrefs(applicationContext)
            renderer = CountdownWallpaperRenderer(applicationContext)
            loadPreferences()
            prefs.registerOnSharedPreferenceChangeListener(this)
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            drawFrame()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isSurfaceVisible = visible
            handler.removeCallbacks(tickRunnable)
            if (visible) {
                loadPreferences()
                // Immediately resync to real hardware clock and resume 1000ms loop
                drawFrame()
                scheduleNextTick()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            isSurfaceVisible = false
            handler.removeCallbacks(tickRunnable)
        }

        override fun onDestroy() {
            isSurfaceVisible = false
            handler.removeCallbacks(tickRunnable)
            if (::prefs.isInitialized) {
                prefs.unregisterOnSharedPreferenceChangeListener(this)
            }
            super.onDestroy()
        }

        override fun onSharedPreferenceChanged(
            sharedPreferences: SharedPreferences?,
            key: String?
        ) {
            if (key == WallpaperPreferences.KEY_DEADLINE_MODE ||
                key == WallpaperPreferences.KEY_LOCKSCREEN_PADDING
            ) {
                loadPreferences()
                handler.post {
                    if (isSurfaceVisible || surfaceWidth > 0) {
                        drawFrame()
                    }
                }
            }
        }

        private fun loadPreferences() {
            if (!::prefs.isInitialized) return
            deadlineMode = WallpaperPreferences.getDeadlineMode(prefs)
            lockscreenPadding = WallpaperPreferences.isLockscreenPaddingEnabled(prefs)
        }

        private fun scheduleNextTick() {
            if (!isSurfaceVisible) return
            val now = System.currentTimeMillis()
            // Align cleanly to the hardware clock second boundary (~1000ms cadence)
            val delayMs = (1_000L - (now % 1_000L)).coerceIn(50L, 1_000L)
            handler.removeCallbacks(tickRunnable)
            handler.postDelayed(tickRunnable, delayMs)
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            if (!holder.surface.isValid) return

            val canvas = try {
                holder.lockCanvas()
            } catch (_: Exception) {
                null
            } ?: return

            try {
                val drawW = if (canvas.width > 0) canvas.width else surfaceWidth
                val drawH = if (canvas.height > 0) canvas.height else surfaceHeight
                val snapshot = ExamCountdownCalculator.calculate(
                    nowMillis = System.currentTimeMillis(),
                    deadlineMode = deadlineMode,
                    lockscreenPadding = lockscreenPadding
                )
                renderer.draw(canvas, drawW, drawH, snapshot)
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (_: Exception) {
                    // Surface may have been torn down mid-frame
                }
            }
        }
    }
}
