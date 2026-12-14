package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.CountdownSnapshot
import com.example.DeadlineMode
import com.example.ExamCountdownCalculator
import com.example.ExamPaper
import com.example.MainActivity
import com.example.R
import com.example.WallpaperPreferences
import com.example.ui.theme.AmoledColors

/**
 * Pure AMOLED black (#000000) Jetpack Glance home screen widget mirroring the exact
 * ExamCountdownCalculator math, color scheme, stress telemetry, December 2026 calendar grid,
 * and Class X Revisionary Exams schedule without requiring the live wallpaper.
 */
class ExamCountdownGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, MEDIUM_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = ExamCountdownCalculator.calculate(
            nowMillis = System.currentTimeMillis(),
            deadlineMode = WallpaperPreferences.getDeadlineMode(context),
            lockscreenPadding = false
        )
        // Render calendar grid bitmap once before provideContent to obey RemoteViews memory caps
        val calendarBitmap = WidgetCalendarBitmapRenderer.render(context, initialSnapshot)

        provideContent {
            val prefs = currentState<Preferences>()
            // Reading revision key ensures recomposition whenever updateAppWidgetState fires
            @Suppress("UNUSED_VARIABLE")
            val revision = prefs[KEY_REVISION] ?: 0L
            val activeContext = LocalContext.current
            val liveSnapshot = ExamCountdownCalculator.calculate(
                nowMillis = System.currentTimeMillis(),
                deadlineMode = WallpaperPreferences.getDeadlineMode(activeContext),
                lockscreenPadding = false
            )
            ExamCountdownWidgetContent(
                snapshot = liveSnapshot,
                calendarBitmap = calendarBitmap
            )
        }
    }

    companion object {
        val KEY_REVISION = longPreferencesKey("countdown_widget_revision")

        val COMPACT_SIZE = DpSize(250.dp, 110.dp)
        val MEDIUM_SIZE = DpSize(250.dp, 220.dp)
        val EXPANDED_SIZE = DpSize(280.dp, 360.dp)
    }
}

@Composable
private fun ExamCountdownWidgetContent(
    snapshot: CountdownSnapshot,
    calendarBitmap: Bitmap
) {
    val size = LocalSize.current
    val isExpanded = size.height >= 330.dp
    val isMediumOrLarger = size.height >= 200.dp

    val context = LocalContext.current

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_amoled))
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.Top
    ) {
        // 1. TOP HEADER BAR + HERO COUNTDOWN
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.getString(R.string.hero_label),
                style = TextStyle(
                    color = ColorProvider(AmoledColors.CrimsonHero),
                    fontSize = if (isMediumOrLarger) 9.sp else 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )

            Spacer(modifier = GlanceModifier.width(6.dp))

            // Instant hardware clock resync action (no pause/start/stop/reset controls)
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.widget_badge_crimson))
                    .clickable(actionRunCallback<RefreshExamWidgetAction>())
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.widget_sync_label),
                    style = TextStyle(
                        color = ColorProvider(AmoledColors.CrimsonHero),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(if (isMediumOrLarger) 4.dp else 2.dp))

        // Giant bold monospace HHH:MM:SS with crimson seconds highlight
        val heroFontSize = when {
            snapshot.formattedNetStudyTime.length > 9 -> if (isMediumOrLarger) 30.sp else 26.sp
            isExpanded -> 38.sp
            isMediumOrLarger -> 36.sp
            else -> 30.sp
        }
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snapshot.netHoursMinutesPrefix,
                style = TextStyle(
                    color = ColorProvider(AmoledColors.TextWhite),
                    fontSize = heroFontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1
            )
            Text(
                text = snapshot.netSecondsPart,
                style = TextStyle(
                    color = ColorProvider(AmoledColors.CrimsonHero),
                    fontSize = heroFontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1
            )
        }

        if (isMediumOrLarger) {
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = context.getString(R.string.hero_subcaption),
                style = TextStyle(
                    color = ColorProvider(AmoledColors.TextMuted),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.height(if (isMediumOrLarger) 8.dp else 5.dp))

        // 2. 3-COLUMN STRESS TELEMETRY STRIP (#080808 fill, 1dp #222222 border)
        WidgetTelemetryStrip(
            snapshot = snapshot,
            compact = !isMediumOrLarger
        )

        // 3. EXPIRED BANNER OR EXPANDED DECEMBER 2026 CALENDAR GRID
        if (isExpanded) {
            Spacer(modifier = GlanceModifier.height(8.dp))
            Image(
                provider = ImageProvider(calendarBitmap),
                contentDescription = context.getString(R.string.cd_widget_calendar),
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
            )
        } else if (snapshot.isPastDec2026) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ImageProvider(R.drawable.widget_badge_crimson))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.deadline_expired_banner),
                    style = TextStyle(
                        color = ColorProvider(AmoledColors.CrimsonHero),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(if (isMediumOrLarger) 8.dp else 5.dp))

        // 4. BOTTOM EXAM ROUTINE CARD (CLASS X REVISIONARY EXAMS, 12:00 PM - 3:00 PM)
        if (isMediumOrLarger) {
            WidgetExamRoutineCard(snapshot = snapshot)
        } else {
            WidgetCompactExamFooter(snapshot = snapshot)
        }
    }
}

@Composable
private fun WidgetTelemetryStrip(
    snapshot: CountdownSnapshot,
    compact: Boolean
) {
    val labelSize = if (compact) 7.sp else 8.sp
    val valueSize = if (compact) 12.sp else 14.sp

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ImageProvider(R.drawable.widget_card_dark))
            .padding(horizontal = 6.dp, vertical = if (compact) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetTelemetryColumn(
            label = "RAW CLOCK",
            value = snapshot.formattedRawClockHours,
            valueColor = AmoledColors.TextWhite,
            labelSize = labelSize,
            valueSize = valueSize,
            modifier = GlanceModifier.defaultWeight()
        )
        Box(
            modifier = GlanceModifier
                .width(1.dp)
                .height(if (compact) 22.dp else 26.dp)
                .background(ColorProvider(AmoledColors.TelemetryBorder))
        ) {}
        WidgetTelemetryColumn(
            label = "ROUTINE LOSS",
            value = snapshot.formattedRoutineLostHours,
            valueColor = AmoledColors.CrimsonLoss,
            labelSize = labelSize,
            valueSize = valueSize,
            modifier = GlanceModifier.defaultWeight()
        )
        Box(
            modifier = GlanceModifier
                .width(1.dp)
                .height(if (compact) 22.dp else 26.dp)
                .background(ColorProvider(AmoledColors.TelemetryBorder))
        ) {}
        WidgetTelemetryColumn(
            label = "PER PAPER (7)",
            value = snapshot.formattedAvgHoursPerPaper,
            valueColor = AmoledColors.AmberPaper,
            labelSize = labelSize,
            valueSize = valueSize,
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

@Composable
private fun WidgetTelemetryColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    labelSize: androidx.compose.ui.unit.TextUnit,
    valueSize: androidx.compose.ui.unit.TextUnit,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = ColorProvider(AmoledColors.TextMuted),
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(1.dp))
        Text(
            text = value,
            style = TextStyle(
                color = ColorProvider(valueColor),
                fontSize = valueSize,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetCompactExamFooter(snapshot: CountdownSnapshot) {
    val cutoffTag = if (snapshot.deadlineMode == DeadlineMode.END_OF_DEC_31) {
        "DEC 31 11:59 PM"
    } else {
        "DEC 31 12:00 AM"
    }
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ImageProvider(R.drawable.widget_card_dark))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = snapshot.nextExamSummary ?: "CLASS X EXAMS • 12–3 PM",
            style = TextStyle(
                color = ColorProvider(
                    if (snapshot.nextExamSummary != null) AmoledColors.CrimsonHero else AmoledColors.TextMuted
                ),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(
            text = cutoffTag,
            style = TextStyle(
                color = ColorProvider(AmoledColors.FutureCellSublabel),
                fontSize = 7.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = FontFamily.Monospace
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetExamRoutineCard(snapshot: CountdownSnapshot) {
    val widgetWidth = LocalSize.current.width
    val row0 = snapshot.examPapers.filter { it.rowIndex == 0 }
    val row1 = snapshot.examPapers.filter { it.rowIndex == 1 }

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ImageProvider(R.drawable.widget_card_dark))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CLASS X • 12–3 PM",
                style = TextStyle(
                    color = ColorProvider(AmoledColors.TextMuted),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            snapshot.nextExamSummary?.let { next ->
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                    text = next,
                    style = TextStyle(
                        color = ColorProvider(AmoledColors.CrimsonHero),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(1.dp)
                .background(ColorProvider(AmoledColors.PastCellBorder))
        ) {}
        Spacer(modifier = GlanceModifier.height(4.dp))

        if (widgetWidth >= 330.dp) {
            WidgetExamPaperRow(papers = row0, fontSizeSp = 8)
            Spacer(modifier = GlanceModifier.height(3.dp))
            WidgetExamPaperRow(papers = row1, fontSizeSp = 7)
        } else {
            WidgetExamPaperRow(papers = row0, fontSizeSp = 7)
            Spacer(modifier = GlanceModifier.height(2.dp))
            WidgetExamPaperRow(papers = row1.take(2), fontSizeSp = 7)
            Spacer(modifier = GlanceModifier.height(2.dp))
            WidgetExamPaperRow(papers = row1.drop(2), fontSizeSp = 7)
        }
    }
}

@Composable
private fun WidgetExamPaperRow(
    papers: List<ExamPaper>,
    fontSizeSp: Int
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        papers.forEachIndexed { index, paper ->
            val daySuffix = if (paper.isNextUpcoming && paper.daysRemaining != null) {
                if (paper.daysRemaining == 0) " [TODAY]" else " [${paper.daysRemaining}D]"
            } else {
                ""
            }
            Text(
                text = "${paper.dateLabel}: ${paper.subjectLabel}$daySuffix",
                style = TextStyle(
                    color = ColorProvider(
                        if (paper.isNextUpcoming) AmoledColors.CrimsonHero else AmoledColors.FutureCellNumber
                    ),
                    fontSize = fontSizeSp.sp,
                    fontWeight = if (paper.isNextUpcoming) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1
            )
            if (index < papers.lastIndex) {
                Text(
                    text = " • ",
                    style = TextStyle(
                        color = ColorProvider(AmoledColors.TextSubtle),
                        fontSize = fontSizeSp.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
