package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.CalendarDayCell
import com.example.CalendarDayState
import com.example.CountdownSnapshot
import com.example.ExamCountdownCalculator
import com.example.ExamPaper
import com.example.R
import com.example.ui.theme.AmoledColors
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.min

/**
 * Live interactive Jetpack Compose preview mirroring the exact CountdownWallpaperService layout.
 * Driven by the exact same CountdownSnapshot from ExamCountdownCalculator.
 */
@Composable
fun WallpaperLivePreview(
    snapshot: CountdownSnapshot,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .background(AmoledColors.PureBlack)
            .testTag("wallpaper_live_preview"),
        contentAlignment = Alignment.TopCenter
    ) {
        val containerW = maxWidth
        val containerH = maxHeight

        // Responsive scale unit relative to a 360dp x 580dp preview viewport
        val s = min(containerW.value / 360f, containerH.value / 560f).coerceIn(0.62f, 1.45f)

        val topMarginDp = (containerH.value * snapshot.topMarginFraction).dp
        val horizontalPad = (12f * s).dp
        val sectionGap = (10f * s).dp
        val cellGap = (3.5f * s).dp

        // Calculate cell height so all 5 rows + 3 other sections always fit cleanly inside the preview
        val availableAfterTop = (containerH.value - topMarginDp.value - 8f * s).coerceAtLeast(220f)
        val nonGridEstimate = (
            74f + // hero
            54f + // telemetry
            (if (snapshot.isPastDec2026) 36f else 18f) + // calendar header
            14f + // weekdays
            66f + // exam card
            sectionGap.value * 3f + 16f
        ) * s
        val maxGridH = (availableAfterTop - nonGridEstimate).coerceAtLeast(110f * s)
        val cellH = (((maxGridH - cellGap.value * 4f) / 5f).coerceIn(22f * s, 46f * s)).dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad)
                .padding(top = topMarginDp, bottom = (6f * s).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. TOP HERO COUNTDOWN
            HeroCountdownSection(
                snapshot = snapshot,
                scale = s
            )

            Spacer(modifier = Modifier.height(sectionGap))

            // 2. 3-COLUMN STRESS TELEMETRY STRIP
            StressTelemetryStrip(
                snapshot = snapshot,
                scale = s
            )

            Spacer(modifier = Modifier.height(sectionGap))

            // 3. DYNAMIC DECEMBER 2026 CALENDAR GRID
            DecemberCalendarGrid(
                snapshot = snapshot,
                cellHeight = cellH,
                cellGap = cellGap,
                scale = s
            )

            Spacer(modifier = Modifier.height(sectionGap))

            // 4. BOTTOM EXAM ROUTINE CARD
            ExamRoutineCard(
                snapshot = snapshot,
                scale = s
            )
        }
    }
}

@Composable
private fun HeroCountdownSection(
    snapshot: CountdownSnapshot,
    scale: Float
) {
    val digitCount = snapshot.formattedNetStudyTime.length
    val baseDigitSp = if (digitCount > 9) 34f else 42f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_countdown_section"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.hero_label),
            color = AmoledColors.CrimsonHero,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (9.5f * scale).sp,
            letterSpacing = (0.9f * scale).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height((3f * scale).dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = AmoledColors.TextWhite)) {
                    append(snapshot.netHoursMinutesPrefix)
                }
                withStyle(SpanStyle(color = AmoledColors.CrimsonHero)) {
                    append(snapshot.netSecondsPart)
                }
            },
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (baseDigitSp * scale).sp,
            lineHeight = ((baseDigitSp + 4f) * scale).sp,
            letterSpacing = (-1.0f * scale).sp,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.testTag("hero_countdown_digits")
        )

        Spacer(modifier = Modifier.height((3f * scale).dp))

        Text(
            text = stringResource(R.string.hero_subcaption),
            color = AmoledColors.TextMuted,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (8.2f * scale).sp,
            letterSpacing = (0.3f * scale).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StressTelemetryStrip(
    snapshot: CountdownSnapshot,
    scale: Float
) {
    val shape = RoundedCornerShape((4f * scale).dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AmoledColors.TelemetryFill)
            .border(1.dp, AmoledColors.TelemetryBorder, shape)
            .padding(vertical = (8f * scale).dp)
            .testTag("telemetry_strip"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TelemetryMetricColumn(
            label = stringResource(R.string.telemetry_raw_clock),
            value = snapshot.formattedRawClockHours,
            valueColor = AmoledColors.TextWhite,
            scale = scale,
            modifier = Modifier
                .weight(1f)
                .testTag("telemetry_raw_clock_value")
        )

        Box(
            modifier = Modifier
                .width(1.dp)
                .height((28f * scale).dp)
                .background(AmoledColors.TelemetryBorder)
        )

        TelemetryMetricColumn(
            label = stringResource(R.string.telemetry_routine_loss),
            value = snapshot.formattedRoutineLostHours,
            valueColor = AmoledColors.CrimsonLoss,
            scale = scale,
            modifier = Modifier
                .weight(1f)
                .testTag("telemetry_routine_loss_value")
        )

        Box(
            modifier = Modifier
                .width(1.dp)
                .height((28f * scale).dp)
                .background(AmoledColors.TelemetryBorder)
        )

        TelemetryMetricColumn(
            label = stringResource(R.string.telemetry_per_paper),
            value = snapshot.formattedAvgHoursPerPaper,
            valueColor = AmoledColors.AmberPaper,
            scale = scale,
            modifier = Modifier
                .weight(1f)
                .testTag("telemetry_per_paper_value")
        )
    }
}

@Composable
private fun TelemetryMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = (3f * scale).dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = AmoledColors.TextMuted,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (7.4f * scale).sp,
            letterSpacing = (0.4f * scale).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height((2f * scale).dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (14.5f * scale).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun DecemberCalendarGrid(
    snapshot: CountdownSnapshot,
    cellHeight: Dp,
    cellGap: Dp,
    scale: Float
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("december_calendar_grid")
    ) {
        if (snapshot.isPastDec2026) {
            val bannerShape = RoundedCornerShape((4f * scale).dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(bannerShape)
                    .background(AmoledColors.TodayCellFill)
                    .border(1.5.dp, AmoledColors.CrimsonHero, bannerShape)
                    .padding(vertical = (5f * scale).dp, horizontal = (8f * scale).dp)
                    .testTag("deadline_expired_banner"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.deadline_expired_banner),
                    color = AmoledColors.CrimsonHero,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (9.2f * scale).sp,
                    letterSpacing = (0.6f * scale).sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height((5f * scale).dp))
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DECEMBER 2026",
                    color = AmoledColors.FutureCellNumber,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (8.5f * scale).sp,
                    letterSpacing = (0.7f * scale).sp
                )
                Text(
                    text = "9H NET / DAY",
                    color = AmoledColors.FutureCellSublabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = (7.5f * scale).sp,
                    letterSpacing = (0.4f * scale).sp
                )
            }
            Spacer(modifier = Modifier.height((4f * scale).dp))
        }

        // Weekday header row MON - SUN
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(cellGap)
        ) {
            ExamCountdownCalculator.WEEKDAY_LABELS.forEach { weekday ->
                Text(
                    text = weekday,
                    color = AmoledColors.FutureCellSublabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (7.4f * scale).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height((3f * scale).dp))

        // Build 35 slots (5 rows x 7 columns), Dec 1 starts on Tuesday (index 1)
        val slots: List<CalendarDayCell?> = buildList(35) {
            repeat(ExamCountdownCalculator.DEC_2026_START_COLUMN_INDEX) { add(null) }
            addAll(snapshot.calendarDays)
            while (size < 35) add(null)
        }

        Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
            for (row in 0 until 5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cellGap)
                ) {
                    for (col in 0 until 7) {
                        val cell = slots[row * 7 + col]
                        if (cell == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(cellHeight)
                            )
                        } else {
                            CalendarDayBox(
                                cell = cell,
                                height = cellHeight,
                                scale = scale,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayBox(
    cell: CalendarDayCell,
    height: Dp,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape((3f * scale).dp)

    when (cell.state) {
        CalendarDayState.PAST -> {
            Box(
                modifier = modifier
                    .height(height)
                    .clip(shape)
                    .background(AmoledColors.PastCellFill)
                    .border(1.dp, AmoledColors.PastCellBorder, shape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = cell.dayOfMonth.toString(),
                    color = AmoledColors.PastCellNumber,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (11.5f * scale).sp,
                    maxLines = 1,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                )

                // Bold crimson (#CC1111) diagonal X across the cell
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val insetX = size.width * 0.16f
                    val insetY = size.height * 0.16f
                    val strokePx = (1.8f * scale).dp.toPx()
                    drawLine(
                        color = AmoledColors.CrimsonCross,
                        start = Offset(insetX, insetY),
                        end = Offset(size.width - insetX, size.height - insetY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Square
                    )
                    drawLine(
                        color = AmoledColors.CrimsonCross,
                        start = Offset(size.width - insetX, insetY),
                        end = Offset(insetX, size.height - insetY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Square
                    )
                }
            }
        }

        CalendarDayState.TODAY -> {
            Box(
                modifier = modifier
                    .height(height)
                    .clip(shape)
                    .background(AmoledColors.TodayCellFill)
                    .border(2.dp, AmoledColors.TodayCellBorder, shape)
                    .padding(horizontal = (2f * scale).dp, vertical = (2.5f * scale).dp)
                    .testTag("calendar_today_cell"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = cell.dayOfMonth.toString(),
                        color = AmoledColors.TextWhite,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11.5f * scale).sp,
                        lineHeight = (12.5f * scale).sp,
                        maxLines = 1,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                    )

                    Text(
                        text = cell.remainingNetStudyHoursFormatted,
                        color = AmoledColors.CrimsonHero,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (7.2f * scale).sp,
                        lineHeight = (8.2f * scale).sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                    )

                    // Mini red elapsed progress bar along the bottom
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (2f * scale).dp)
                            .height((3f * scale).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(AmoledColors.TodayProgressTrack)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(cell.elapsedFraction.coerceIn(0.02f, 1f))
                                .background(AmoledColors.CrimsonHero)
                        )
                    }
                }
            }
        }

        CalendarDayState.FUTURE -> {
            Box(
                modifier = modifier
                    .height(height)
                    .clip(shape)
                    .background(AmoledColors.FutureCellFill)
                    .border(1.dp, AmoledColors.FutureCellBorder, shape)
                    .padding(vertical = (2f * scale).dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = cell.dayOfMonth.toString(),
                        color = AmoledColors.FutureCellNumber,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11.2f * scale).sp,
                        lineHeight = (12.5f * scale).sp,
                        maxLines = 1,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = cell.remainingNetStudyHoursFormatted,
                        color = AmoledColors.FutureCellSublabel,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = (7.2f * scale).sp,
                        lineHeight = (8.5f * scale).sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamRoutineCard(
    snapshot: CountdownSnapshot,
    scale: Float
) {
    val shape = RoundedCornerShape((4f * scale).dp)
    val row0 = snapshot.examPapers.filter { it.rowIndex == 0 }
    val row1 = snapshot.examPapers.filter { it.rowIndex == 1 }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AmoledColors.ExamCardFill)
            .border(1.dp, AmoledColors.ExamCardBorder, shape)
            .padding(horizontal = (8f * scale).dp, vertical = (7f * scale).dp)
            .testTag("exam_routine_card"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CLASS X REVISIONARY • 12–3 PM",
                color = AmoledColors.TextMuted,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (7.2f * scale).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            snapshot.nextExamSummary?.let { nextText ->
                Spacer(modifier = Modifier.width((6f * scale).dp))
                Text(
                    text = nextText,
                    color = AmoledColors.CrimsonHero,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (7.2f * scale).sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height((4f * scale).dp))
        HorizontalDivider(thickness = 1.dp, color = AmoledColors.PastCellBorder)
        Spacer(modifier = Modifier.height((5f * scale).dp))

        ExamPaperLine(papers = row0, fontSizeSp = 7.8f * scale)
        Spacer(modifier = Modifier.height((3.5f * scale).dp))
        ExamPaperLine(papers = row1, fontSizeSp = 6.9f * scale)
    }
}

@Composable
private fun ExamPaperLine(
    papers: List<ExamPaper>,
    fontSizeSp: Float
) {
    val line = buildAnnotatedString {
        papers.forEachIndexed { index, paper ->
            val dayTag = if (paper.isNextUpcoming && paper.daysRemaining != null) {
                if (paper.daysRemaining == 0) " [TODAY]" else " [${paper.daysRemaining}D]"
            } else {
                ""
            }
            withStyle(
                SpanStyle(
                    color = if (paper.isNextUpcoming) {
                        AmoledColors.CrimsonHero
                    } else {
                        AmoledColors.FutureCellNumber
                    },
                    fontWeight = if (paper.isNextUpcoming) FontWeight.Bold else FontWeight.Normal
                )
            ) {
                append("${paper.dateLabel}: ${paper.subjectLabel}$dayTag")
            }
            if (index < papers.lastIndex) {
                withStyle(SpanStyle(color = AmoledColors.TextSubtle)) {
                    append("  •  ")
                }
            }
        }
    }

    Text(
        text = line,
        fontFamily = JetBrainsMonoFamily,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp + 2.5f).sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}
