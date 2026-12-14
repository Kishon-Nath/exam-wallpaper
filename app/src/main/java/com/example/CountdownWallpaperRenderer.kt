package com.example

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import kotlin.math.max
import kotlin.math.min

/**
 * High-contrast pure AMOLED black (#000000) native Canvas renderer for CountdownWallpaperService.
 * Uses responsive layout scaling calibrated for 1080x2400 screens and adapts to any aspect ratio.
 */
class CountdownWallpaperRenderer(context: Context) {

    private val monoRegular: Typeface
    private val monoBold: Typeface

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.SQUARE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isSubpixelText = true
    }

    private val rect = RectF()

    init {
        val loaded = try {
            ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        } catch (_: Exception) {
            null
        }
        monoRegular = loaded ?: Typeface.MONOSPACE
        monoBold = Typeface.create(monoRegular, Typeface.BOLD)
    }

    fun draw(canvas: Canvas, width: Int, height: Int, snapshot: CountdownSnapshot) {
        if (width <= 0 || height <= 0) return

        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Pure AMOLED Black background (#000000)
        canvas.drawColor(COLOR_PURE_BLACK)

        val topMargin = h * snapshot.topMarginFraction
        val bottomMargin = h * 0.055f
        val availableHeight = max(100f, h - topMargin - bottomMargin)

        // Responsive scaling: constrain width on wide/tablet displays while filling 92% on 1080x2400
        val contentWidth = min(w * 0.92f, h * 0.52f)
        val contentLeft = (w - contentWidth) / 2f
        val contentRight = contentLeft + contentWidth
        val centerX = w / 2f

        // Base unit calibrated to 1000 logical width units & 1720 logical height units
        val u = min(contentWidth / 1000f, availableHeight / 1720f)
        val border1 = max(1.5f, 2.5f * u)
        val border2 = max(3.0f, 5.0f * u)

        // Compute total planned layout height to softly center vertically within available band
        val heroHeight = 310f * u
        val gap1 = 44f * u
        val telemetryHeight = 166f * u
        val gap2 = 46f * u
        val calHeaderHeight = if (snapshot.isPastDec2026) 92f * u else 40f * u
        val calWeekdayHeight = 34f * u
        val cellGap = 11f * u
        val cellW = (contentWidth - cellGap * 6f) / 7f
        val cellH = min(cellW * 0.94f, 128f * u)
        val calGridHeight = cellH * 5f + cellGap * 4f
        val gap3 = 44f * u
        val examCardHeight = 204f * u

        val totalBlockHeight =
            heroHeight + gap1 + telemetryHeight + gap2 + calHeaderHeight + calWeekdayHeight +
                calGridHeight + gap3 + examCardHeight

        val extraVerticalSpace = max(0f, availableHeight - totalBlockHeight)
        var cursorY = topMargin + extraVerticalSpace * 0.22f

        // =========================================================================
        // SECTION 1: TOP HERO COUNTDOWN
        // =========================================================================
        drawHeroCountdown(
            canvas = canvas,
            centerX = centerX,
            topY = cursorY,
            contentWidth = contentWidth,
            u = u,
            snapshot = snapshot
        )
        cursorY += heroHeight + gap1

        // =========================================================================
        // SECTION 2: 3-COLUMN STRESS TELEMETRY STRIP
        // =========================================================================
        drawTelemetryStrip(
            canvas = canvas,
            left = contentLeft,
            top = cursorY,
            width = contentWidth,
            height = telemetryHeight,
            borderWidth = border1,
            u = u,
            snapshot = snapshot
        )
        cursorY += telemetryHeight + gap2

        // =========================================================================
        // SECTION 3: DYNAMIC DECEMBER 2026 CALENDAR GRID
        // =========================================================================
        drawCalendarSection(
            canvas = canvas,
            left = contentLeft,
            right = contentRight,
            top = cursorY,
            headerHeight = calHeaderHeight,
            weekdayHeight = calWeekdayHeight,
            cellW = cellW,
            cellH = cellH,
            cellGap = cellGap,
            border1 = border1,
            border2 = border2,
            u = u,
            snapshot = snapshot
        )
        cursorY += calHeaderHeight + calWeekdayHeight + calGridHeight + gap3

        // =========================================================================
        // SECTION 4: BOTTOM EXAM ROUTINE CARD
        // =========================================================================
        drawExamRoutineCard(
            canvas = canvas,
            left = contentLeft,
            top = cursorY,
            width = contentWidth,
            height = examCardHeight,
            borderWidth = border1,
            u = u,
            snapshot = snapshot
        )
    }

    private fun drawHeroCountdown(
        canvas: Canvas,
        centerX: Float,
        topY: Float,
        contentWidth: Float,
        u: Float,
        snapshot: CountdownSnapshot
    ) {
        // Uppercase crimson label
        textPaint.typeface = monoBold
        textPaint.color = COLOR_CRIMSON_HERO
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.letterSpacing = 0.08f
        fitTextSize(
            paint = textPaint,
            text = HERO_LABEL,
            maxWidth = contentWidth * 0.98f,
            preferredSize = 27f * u
        )
        val labelBaseline = topY + textPaint.textSize
        canvas.drawText(HERO_LABEL, centerX, labelBaseline, textPaint)

        // Giant bold monospace HHH:MM:SS with crimson seconds highlight
        textPaint.typeface = monoBold
        textPaint.letterSpacing = -0.02f
        textPaint.textAlign = Paint.Align.LEFT
        fitTextSize(
            paint = textPaint,
            text = snapshot.formattedNetStudyTime,
            maxWidth = contentWidth * 0.98f,
            preferredSize = 152f * u
        )

        val prefix = snapshot.netHoursMinutesPrefix
        val seconds = snapshot.netSecondsPart
        val prefixW = textPaint.measureText(prefix)
        val secondsW = textPaint.measureText(seconds)
        val totalW = prefixW + secondsW
        val startX = centerX - totalW / 2f
        val digitsBaseline = labelBaseline + 32f * u + textPaint.textSize * 0.90f

        textPaint.color = COLOR_WHITE
        canvas.drawText(prefix, startX, digitsBaseline, textPaint)

        textPaint.color = COLOR_CRIMSON_HERO
        canvas.drawText(seconds, startX + prefixW, digitsBaseline, textPaint)

        // Muted gray sub-caption
        textPaint.typeface = monoRegular
        textPaint.color = COLOR_TEXT_MUTED
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.letterSpacing = 0.04f
        fitTextSize(
            paint = textPaint,
            text = HERO_SUBCAPTION,
            maxWidth = contentWidth * 0.98f,
            preferredSize = 23f * u
        )
        val subBaseline = digitsBaseline + 44f * u
        canvas.drawText(HERO_SUBCAPTION, centerX, subBaseline, textPaint)
        textPaint.letterSpacing = 0f
    }

    private fun drawTelemetryStrip(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        borderWidth: Float,
        u: Float,
        snapshot: CountdownSnapshot
    ) {
        val radius = 8f * u
        rect.set(left, top, left + width, top + height)

        fillPaint.color = COLOR_TELEMETRY_FILL
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        strokePaint.color = COLOR_TELEMETRY_BORDER
        strokePaint.strokeWidth = borderWidth
        canvas.drawRoundRect(rect, radius, radius, strokePaint)

        val colW = width / 3f
        // Vertical dividers
        canvas.drawLine(
            left + colW,
            top + height * 0.18f,
            left + colW,
            top + height * 0.82f,
            strokePaint
        )
        canvas.drawLine(
            left + colW * 2f,
            top + height * 0.18f,
            left + colW * 2f,
            top + height * 0.82f,
            strokePaint
        )

        drawTelemetryColumn(
            canvas = canvas,
            colCenterX = left + colW * 0.5f,
            colWidth = colW * 0.90f,
            top = top,
            height = height,
            label = "RAW CLOCK",
            value = snapshot.formattedRawClockHours,
            valueColor = COLOR_WHITE,
            u = u
        )
        drawTelemetryColumn(
            canvas = canvas,
            colCenterX = left + colW * 1.5f,
            colWidth = colW * 0.90f,
            top = top,
            height = height,
            label = "ROUTINE LOSS",
            value = snapshot.formattedRoutineLostHours,
            valueColor = COLOR_CRIMSON_LOSS,
            u = u
        )
        drawTelemetryColumn(
            canvas = canvas,
            colCenterX = left + colW * 2.5f,
            colWidth = colW * 0.90f,
            top = top,
            height = height,
            label = "PER PAPER (7)",
            value = snapshot.formattedAvgHoursPerPaper,
            valueColor = COLOR_AMBER_PAPER,
            u = u
        )
    }

    private fun drawTelemetryColumn(
        canvas: Canvas,
        colCenterX: Float,
        colWidth: Float,
        top: Float,
        height: Float,
        label: String,
        value: String,
        valueColor: Int,
        u: Float
    ) {
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = monoBold
        textPaint.letterSpacing = 0.05f
        textPaint.color = COLOR_TEXT_MUTED
        fitTextSize(textPaint, label, colWidth, 21f * u)
        canvas.drawText(label, colCenterX, top + height * 0.36f, textPaint)

        textPaint.typeface = monoBold
        textPaint.letterSpacing = -0.01f
        textPaint.color = valueColor
        fitTextSize(textPaint, value, colWidth, 45f * u)
        canvas.drawText(value, colCenterX, top + height * 0.78f, textPaint)
        textPaint.letterSpacing = 0f
    }

    private fun drawCalendarSection(
        canvas: Canvas,
        left: Float,
        right: Float,
        top: Float,
        headerHeight: Float,
        weekdayHeight: Float,
        cellW: Float,
        cellH: Float,
        cellGap: Float,
        border1: Float,
        border2: Float,
        u: Float,
        snapshot: CountdownSnapshot
    ) {
        val width = right - left
        if (snapshot.isPastDec2026) {
            val bannerH = 54f * u
            rect.set(left, top, right, top + bannerH)
            fillPaint.color = COLOR_TODAY_FILL
            canvas.drawRoundRect(rect, 6f * u, 6f * u, fillPaint)
            strokePaint.color = COLOR_CRIMSON_HERO
            strokePaint.strokeWidth = border2
            canvas.drawRoundRect(rect, 6f * u, 6f * u, strokePaint)

            textPaint.typeface = monoBold
            textPaint.color = COLOR_CRIMSON_HERO
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.letterSpacing = 0.06f
            fitTextSize(textPaint, EXPIRED_BANNER, width * 0.94f, 26f * u)
            val textY = top + bannerH / 2f + textPaint.textSize * 0.35f
            canvas.drawText(EXPIRED_BANNER, (left + right) / 2f, textY, textPaint)
            textPaint.letterSpacing = 0f
        } else {
            textPaint.typeface = monoBold
            textPaint.color = COLOR_TEXT_FUTURE
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.letterSpacing = 0.07f
            textPaint.textSize = 23f * u
            canvas.drawText("DECEMBER 2026", left, top + 24f * u, textPaint)

            textPaint.typeface = monoRegular
            textPaint.color = COLOR_TEXT_DIM
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.letterSpacing = 0.04f
            textPaint.textSize = 20f * u
            canvas.drawText("9H NET / DAY", right, top + 24f * u, textPaint)
            textPaint.letterSpacing = 0f
        }

        // Weekday headers MON..SUN
        val weekdayTop = top + headerHeight
        textPaint.typeface = monoBold
        textPaint.color = COLOR_TEXT_DIM
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 20f * u
        ExamCountdownCalculator.WEEKDAY_LABELS.forEachIndexed { col, dayLabel ->
            val colCenterX = left + col * (cellW + cellGap) + cellW / 2f
            canvas.drawText(dayLabel, colCenterX, weekdayTop + 20f * u, textPaint)
        }

        // 5-row grid (Dec 1, 2026 starts at column index 1 = Tuesday)
        val gridTop = weekdayTop + weekdayHeight
        val cellRadius = 6f * u

        snapshot.calendarDays.forEach { cell ->
            val slot = ExamCountdownCalculator.DEC_2026_START_COLUMN_INDEX + (cell.dayOfMonth - 1)
            val row = slot / 7
            val col = slot % 7
            val cx = left + col * (cellW + cellGap)
            val cy = gridTop + row * (cellH + cellGap)
            val cellCenterX = cx + cellW / 2f

            rect.set(cx, cy, cx + cellW, cy + cellH)

            when (cell.state) {
                CalendarDayState.PAST -> {
                    fillPaint.color = COLOR_PAST_FILL
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, fillPaint)

                    strokePaint.color = COLOR_PAST_BORDER
                    strokePaint.strokeWidth = border1
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, strokePaint)

                    // Dim date number
                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_PAST_NUMBER
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.textSize = min(36f * u, cellH * 0.34f)
                    canvas.drawText(
                        cell.dayOfMonth.toString(),
                        cellCenterX,
                        cy + cellH * 0.58f,
                        textPaint
                    )

                    // Bold crimson diagonal X across the cell
                    crossPaint.color = COLOR_CRIMSON_CROSS
                    crossPaint.strokeWidth = max(2.5f, 5.5f * u)
                    val insetX = cellW * 0.16f
                    val insetY = cellH * 0.16f
                    canvas.drawLine(
                        cx + insetX,
                        cy + insetY,
                        cx + cellW - insetX,
                        cy + cellH - insetY,
                        crossPaint
                    )
                    canvas.drawLine(
                        cx + cellW - insetX,
                        cy + insetY,
                        cx + insetX,
                        cy + cellH - insetY,
                        crossPaint
                    )
                }

                CalendarDayState.TODAY -> {
                    fillPaint.color = COLOR_TODAY_FILL
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, fillPaint)

                    strokePaint.color = COLOR_CRIMSON_HERO
                    strokePaint.strokeWidth = border2
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, strokePaint)

                    // Bold white date number
                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_WHITE
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.textSize = min(38f * u, cellH * 0.35f)
                    canvas.drawText(
                        cell.dayOfMonth.toString(),
                        cellCenterX,
                        cy + cellH * 0.43f,
                        textPaint
                    )

                    // Remaining net study hours left today
                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_CRIMSON_HERO
                    textPaint.textSize = min(22f * u, cellH * 0.21f)
                    fitTextSize(
                        textPaint,
                        cell.remainingNetStudyHoursFormatted,
                        cellW * 0.86f,
                        min(22f * u, cellH * 0.21f)
                    )
                    canvas.drawText(
                        cell.remainingNetStudyHoursFormatted,
                        cellCenterX,
                        cy + cellH * 0.72f,
                        textPaint
                    )

                    // Mini red progress bar along the bottom showing % of today already elapsed
                    val barInset = cellW * 0.10f
                    val barHeight = max(3f, 8f * u)
                    val barTop = cy + cellH - barHeight - max(4f, 8f * u)
                    val barW = cellW - barInset * 2f

                    fillPaint.color = COLOR_TODAY_PROGRESS_TRACK
                    rect.set(cx + barInset, barTop, cx + barInset + barW, barTop + barHeight)
                    canvas.drawRoundRect(rect, barHeight / 2f, barHeight / 2f, fillPaint)

                    val filledW = barW * cell.elapsedFraction.coerceIn(0f, 1f)
                    if (filledW > 0.5f) {
                        fillPaint.color = COLOR_CRIMSON_HERO
                        rect.set(cx + barInset, barTop, cx + barInset + filledW, barTop + barHeight)
                        canvas.drawRoundRect(rect, barHeight / 2f, barHeight / 2f, fillPaint)
                    }
                }

                CalendarDayState.FUTURE -> {
                    fillPaint.color = COLOR_FUTURE_FILL
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, fillPaint)

                    strokePaint.color = COLOR_FUTURE_BORDER
                    strokePaint.strokeWidth = border1
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, strokePaint)

                    // Bright date number
                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_TEXT_FUTURE
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.textSize = min(35f * u, cellH * 0.34f)
                    canvas.drawText(
                        cell.dayOfMonth.toString(),
                        cellCenterX,
                        cy + cellH * 0.46f,
                        textPaint
                    )

                    // 9h label
                    textPaint.typeface = monoRegular
                    textPaint.color = COLOR_TEXT_DIM
                    textPaint.textSize = min(21f * u, cellH * 0.20f)
                    canvas.drawText(
                        cell.remainingNetStudyHoursFormatted,
                        cellCenterX,
                        cy + cellH * 0.78f,
                        textPaint
                    )
                }
            }
        }
    }

    private fun drawExamRoutineCard(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        borderWidth: Float,
        u: Float,
        snapshot: CountdownSnapshot
    ) {
        val radius = 8f * u
        rect.set(left, top, left + width, top + height)

        fillPaint.color = COLOR_TELEMETRY_FILL
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        strokePaint.color = COLOR_TELEMETRY_BORDER
        strokePaint.strokeWidth = borderWidth
        canvas.drawRoundRect(rect, radius, radius, strokePaint)

        val padX = 24f * u
        val innerW = width - padX * 2f

        // Header line: Class X Revisionary Exams (12:00 PM - 3:00 PM) + next exam days left
        val headerY = top + height * 0.25f
        val nextSummary = snapshot.nextExamSummary
        if (nextSummary != null) {
            textPaint.typeface = monoBold
            textPaint.color = COLOR_TEXT_MUTED
            textPaint.textAlign = Paint.Align.LEFT
            fitTextSize(textPaint, "CLASS X REVISIONARY • 12–3 PM", innerW * 0.56f, 20f * u)
            canvas.drawText("CLASS X REVISIONARY • 12–3 PM", left + padX, headerY, textPaint)

            textPaint.color = COLOR_CRIMSON_HERO
            textPaint.textAlign = Paint.Align.RIGHT
            fitTextSize(textPaint, nextSummary, innerW * 0.44f, 20f * u)
            canvas.drawText(nextSummary, left + width - padX, headerY, textPaint)
        } else {
            textPaint.typeface = monoBold
            textPaint.color = COLOR_TEXT_MUTED
            textPaint.textAlign = Paint.Align.CENTER
            fitTextSize(textPaint, "CLASS X REVISIONARY EXAMS • 12:00 PM – 3:00 PM", innerW, 21f * u)
            canvas.drawText(
                "CLASS X REVISIONARY EXAMS • 12:00 PM – 3:00 PM",
                left + width / 2f,
                headerY,
                textPaint
            )
        }

        // Divider line
        val dividerY = top + height * 0.37f
        strokePaint.color = COLOR_PAST_BORDER
        strokePaint.strokeWidth = max(1f, borderWidth * 0.8f)
        canvas.drawLine(left + padX, dividerY, left + width - padX, dividerY, strokePaint)

        val row0 = snapshot.examPapers.filter { it.rowIndex == 0 }
        val row1 = snapshot.examPapers.filter { it.rowIndex == 1 }

        drawExamPaperRow(
            canvas = canvas,
            papers = row0,
            centerX = left + width / 2f,
            baselineY = top + height * 0.62f,
            maxWidth = innerW,
            preferredSize = 23f * u
        )
        drawExamPaperRow(
            canvas = canvas,
            papers = row1,
            centerX = left + width / 2f,
            baselineY = top + height * 0.86f,
            maxWidth = innerW,
            preferredSize = 21f * u
        )
    }

    private fun drawExamPaperRow(
        canvas: Canvas,
        papers: List<ExamPaper>,
        centerX: Float,
        baselineY: Float,
        maxWidth: Float,
        preferredSize: Float
    ) {
        if (papers.isEmpty()) return

        val separator = "  •  "
        val segments = papers.map { paper ->
            val daySuffix = if (paper.isNextUpcoming && paper.daysRemaining != null) {
                if (paper.daysRemaining == 0) " [TODAY]" else " [${paper.daysRemaining}D]"
            } else {
                ""
            }
            "${paper.dateLabel}: ${paper.subjectLabel}$daySuffix" to paper.isNextUpcoming
        }

        val fullLine = segments.joinToString(separator) { it.first }

        textPaint.typeface = monoBold
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.letterSpacing = 0f
        fitTextSize(textPaint, fullLine, maxWidth, preferredSize)

        val sepW = textPaint.measureText(separator)
        var totalWidth = 0f
        val widths = segments.map { (text, _) ->
            val tw = textPaint.measureText(text)
            totalWidth += tw
            tw
        }
        totalWidth += sepW * (segments.size - 1)

        var x = centerX - totalWidth / 2f
        segments.forEachIndexed { index, (text, isNext) ->
            textPaint.typeface = if (isNext) monoBold else monoRegular
            textPaint.color = if (isNext) COLOR_CRIMSON_HERO else COLOR_TEXT_FUTURE
            canvas.drawText(text, x, baselineY, textPaint)
            x += widths[index]

            if (index < segments.lastIndex) {
                textPaint.typeface = monoRegular
                textPaint.color = COLOR_TEXT_SUBTLE
                canvas.drawText(separator, x, baselineY, textPaint)
                x += sepW
            }
        }
    }

    private fun fitTextSize(
        paint: Paint,
        text: String,
        maxWidth: Float,
        preferredSize: Float
    ) {
        paint.textSize = preferredSize
        val measured = paint.measureText(text)
        if (measured > maxWidth && measured > 0f) {
            paint.textSize = preferredSize * (maxWidth / measured)
        }
    }

    companion object {
        private const val HERO_LABEL = "BRUTAL REALITY // NET STUDY TIME LEFT"
        private const val HERO_SUBCAPTION = "AFTER -8H SLEEP • -4H TUITION • -3H MEALS"
        private const val EXPIRED_BANNER = "DEADLINE EXPIRED — EXAMS ACTIVE"

        private val COLOR_PURE_BLACK = Color.parseColor("#000000")
        private val COLOR_WHITE = Color.parseColor("#FFFFFF")
        private val COLOR_CRIMSON_HERO = Color.parseColor("#FF2A2A")
        private val COLOR_CRIMSON_LOSS = Color.parseColor("#FF3B3B")
        private val COLOR_CRIMSON_CROSS = Color.parseColor("#CC1111")
        private val COLOR_AMBER_PAPER = Color.parseColor("#FFB800")

        private val COLOR_TELEMETRY_FILL = Color.parseColor("#080808")
        private val COLOR_TELEMETRY_BORDER = Color.parseColor("#222222")

        private val COLOR_PAST_FILL = Color.parseColor("#0A0A0A")
        private val COLOR_PAST_BORDER = Color.parseColor("#1F1F1F")
        private val COLOR_PAST_NUMBER = Color.parseColor("#444444")

        private val COLOR_TODAY_FILL = Color.parseColor("#1A0505")
        private val COLOR_TODAY_PROGRESS_TRACK = Color.parseColor("#330A0A")

        private val COLOR_FUTURE_FILL = Color.parseColor("#0D0D0D")
        private val COLOR_FUTURE_BORDER = Color.parseColor("#262626")
        private val COLOR_TEXT_FUTURE = Color.parseColor("#DDDDDD")
        private val COLOR_TEXT_MUTED = Color.parseColor("#888888")
        private val COLOR_TEXT_DIM = Color.parseColor("#666666")
        private val COLOR_TEXT_SUBTLE = Color.parseColor("#555555")
    }
}
