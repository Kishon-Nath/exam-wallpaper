package com.example

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.ui.CountdownMainScreen
import com.example.ui.CountdownViewModel
import com.example.ui.theme.ExamCountdownTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

class MainActivity : ComponentActivity() {

    private val viewModel: CountdownViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            ExamCountdownTheme {
                val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                // Strictly sync preview to the real hardware system clock every second while visible
                LaunchedEffect(lifecycleOwner) {
                    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (isActive) {
                            viewModel.syncClock()
                            val now = System.currentTimeMillis()
                            val delayMs = (1_000L - (now % 1_000L)).coerceIn(50L, 1_000L)
                            delay(delayMs)
                        }
                    }
                }

                CountdownMainScreen(
                    snapshot = snapshot,
                    onSetLiveWallpaper = { launchLiveWallpaperPicker() },
                    onToggleLockscreenPadding = { viewModel.toggleLockscreenPadding() },
                    onToggleCutoffMode = { viewModel.toggleDeadlineMode() }
                )
            }
        }
    }

    private fun launchLiveWallpaperPicker() {
        val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this@MainActivity, CountdownWallpaperService::class.java)
            )
        }
        try {
            startActivity(directIntent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(
                    this,
                    R.string.wallpaper_unavailable_toast,
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    this,
                    R.string.wallpaper_unavailable_toast,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
