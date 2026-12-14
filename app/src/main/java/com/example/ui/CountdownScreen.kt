package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.CountdownSnapshot
import com.example.DeadlineMode
import com.example.R
import com.example.ui.theme.AmoledColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily

/**
 * MainActivity screen: pure #000000 AMOLED background.
 * - Top 65% of screen: Live real-time Compose preview of the exact wallpaper layout.
 * - Bottom control bar: ONLY the 3 required buttons (Set Live Wallpaper, Lockscreen Padding toggle, Cutoff toggle).
 * - Adapts to side-by-side layout on wide landscape/tablet screens.
 */
@Composable
fun CountdownMainScreen(
    snapshot: CountdownSnapshot,
    onSetLiveWallpaper: () -> Unit,
    onToggleLockscreenPadding: () -> Unit,
    onToggleCutoffMode: () -> Unit
) {
    Scaffold(
        containerColor = AmoledColors.PureBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledColors.PureBlack)
                .statusBarsPadding()
        ) {
            val isWideLandscape = maxWidth > maxHeight && maxWidth >= 600.dp

            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PreviewFrame(
                        snapshot = snapshot,
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxHeight()
                    )

                    ControlDock(
                        snapshot = snapshot,
                        onSetLiveWallpaper = onSetLiveWallpaper,
                        onToggleLockscreenPadding = onToggleLockscreenPadding,
                        onToggleCutoffMode = onToggleCutoffMode,
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top 65% of screen: Live interactive wallpaper preview
                    Box(
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PreviewFrame(
                            snapshot = snapshot,
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxSize()
                        )
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = AmoledColors.PastCellBorder
                    )

                    // Bottom 35%: Exact 3-button control dock
                    ControlDock(
                        snapshot = snapshot,
                        onSetLiveWallpaper = onSetLiveWallpaper,
                        onToggleLockscreenPadding = onToggleLockscreenPadding,
                        onToggleCutoffMode = onToggleCutoffMode,
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxWidth()
                            .background(AmoledColors.ControlBarSurface)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewFrame(
    snapshot: CountdownSnapshot,
    modifier: Modifier = Modifier
) {
    val frameShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(frameShape)
            .background(AmoledColors.PureBlack)
            .border(1.dp, AmoledColors.TelemetryBorder, frameShape)
    ) {
        WallpaperLivePreview(
            snapshot = snapshot,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ControlDock(
    snapshot: CountdownSnapshot,
    onSetLiveWallpaper: () -> Unit,
    onToggleLockscreenPadding: () -> Unit,
    onToggleCutoffMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val setWallpaperCd = stringResource(R.string.cd_set_live_wallpaper)
    val togglePaddingCd = stringResource(R.string.cd_toggle_padding)
    val toggleCutoffCd = stringResource(R.string.cd_toggle_cutoff)

    val paddingLabel = if (snapshot.lockscreenPadding) {
        stringResource(R.string.btn_lockscreen_padding_on)
    } else {
        stringResource(R.string.btn_lockscreen_padding_off)
    }

    val cutoffLabel = if (snapshot.deadlineMode == DeadlineMode.END_OF_DEC_31) {
        stringResource(R.string.btn_cutoff_end_dec_31)
    } else {
        stringResource(R.string.btn_cutoff_start_dec_31)
    }

    Column(
        modifier = modifier.widthIn(max = 520.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Button 1: Primary SET LIVE WALLPAPER (#D91E1E)
        Button(
            onClick = onSetLiveWallpaper,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AmoledColors.CrimsonPrimaryButton,
                contentColor = AmoledColors.TextWhite
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = setWallpaperCd }
                .testTag("set_live_wallpaper_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Wallpaper,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.btn_set_live_wallpaper),
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Button 2: LOCKSCREEN PADDING: ON / OFF
        OutlinedButton(
            onClick = onToggleLockscreenPadding,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = AmoledColors.ToggleButtonFill,
                contentColor = AmoledColors.TextWhite
            ),
            border = BorderStroke(
                width = 1.dp,
                color = if (snapshot.lockscreenPadding) {
                    AmoledColors.CrimsonHero
                } else {
                    AmoledColors.ToggleButtonBorder
                }
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = togglePaddingCd }
                .testTag("lockscreen_padding_toggle_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.VerticalAlignTop,
                contentDescription = null,
                tint = if (snapshot.lockscreenPadding) {
                    AmoledColors.CrimsonHero
                } else {
                    AmoledColors.TextMuted
                },
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = paddingLabel,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Button 3: CUTOFF: DEC 31 11:59 PM / DEC 31 12:00 AM
        OutlinedButton(
            onClick = onToggleCutoffMode,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = AmoledColors.ToggleButtonFill,
                contentColor = AmoledColors.TextWhite
            ),
            border = BorderStroke(1.dp, AmoledColors.ToggleButtonBorder),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .minimumInteractiveComponentSize()
                .semantics { contentDescription = toggleCutoffCd }
                .testTag("cutoff_mode_toggle_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = AmoledColors.AmberPaper,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = cutoffLabel,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
