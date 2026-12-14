package com.example.ui

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CountdownSnapshot
import com.example.ExamCountdownCalculator
import com.example.WallpaperPreferences
import com.example.widget.ExamCountdownWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel powering the MainActivity live Compose preview and toggle controls.
 * Strictly synced to System.currentTimeMillis() and SharedPreferences ("exam_wallpaper_prefs").
 */
class CountdownViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences = WallpaperPreferences.getPrefs(application)

    private val _snapshot = MutableStateFlow(buildSnapshot())
    val snapshot: StateFlow<CountdownSnapshot> = _snapshot.asStateFlow()

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == WallpaperPreferences.KEY_DEADLINE_MODE ||
            key == WallpaperPreferences.KEY_LOCKSCREEN_PADDING
        ) {
            syncClock()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
    }

    fun syncClock() {
        _snapshot.value = buildSnapshot()
    }

    fun toggleLockscreenPadding() {
        WallpaperPreferences.toggleLockscreenPadding(getApplication())
        syncClock()
    }

    fun toggleDeadlineMode() {
        WallpaperPreferences.toggleDeadlineMode(getApplication())
        syncClock()
        viewModelScope.launch {
            ExamCountdownWidgetUpdater.updateAllWidgets(getApplication())
        }
    }

    private fun buildSnapshot(): CountdownSnapshot {
        val mode = WallpaperPreferences.getDeadlineMode(prefs)
        val paddingEnabled = WallpaperPreferences.isLockscreenPaddingEnabled(prefs)
        return ExamCountdownCalculator.calculate(
            nowMillis = System.currentTimeMillis(),
            deadlineMode = mode,
            lockscreenPadding = paddingEnabled
        )
    }

    override fun onCleared() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        super.onCleared()
    }
}
