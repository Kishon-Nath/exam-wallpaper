package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.CalendarDayState
import com.example.CountdownSnapshot
import com.example.ExamCountdownCalculator
import com.example.R
import kotlin.math.max
import kotlin.math.min

/**
 * Renders the December 2026 5x7 calendar grid (past crimson diagonal X, today's red progress bar
 * & remaining net study hours, future 9h cells, and expired banner) into a compact RGB_565 Bitmap
 * (~432 KB) once before Glance provideContent so RemoteViews bitmap memory stays strictly minimal.
 */
object WidgetCalendarBitmapRenderer {

    private const val BITMAP_WIDTH = 640
    private const val BITMAP_HEIGHT = 360

    fun render(context: Context, snapshot: CountdownSnapshot): Bitmap {
        val bitmap = Bitmap.createBitmap(BITMAP_WIDTH, BITMAP_HEIGHT, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(COLOR_PURE_BLACK)

        val baseFont = try {
            ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        } catch (_: Exception) {
            null
        } ?: Typeface.MONOSPACE
        val monoRegular = baseFont
        val monoBold = Typeface.create(baseFont, Typeface.BOLD)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.SQUARE
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isSubpixelText = true }
        val rect = RectF()

        val padX = 4f
        val left = padX
        val right = BITMAP_WIDTH - padX
        val gridWidth = right - left

        var cursorY = 4f
        if (snapshot.isPastDec2026) {
            val bannerH = 34f
            rect.set(left, cursorY, right, cursorY + bannerH)
            fillPaint.color = COLOR_TODAY_FILL
            canvas.drawRoundRect(rect, 5f, 5f, fillPaint)
            strokePaint.color = COLOR_CRIMSON_HERO
            strokePaint.strokeWidth = 2f
            canvas.drawRoundRect(rect, 5f, 5f, strokePaint)

            textPaint.typeface = monoBold
            textPaint.color = COLOR_CRIMSON_HERO
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = 18f
            canvas.drawText(
                "DEADLINE EXPIRED — EXAMS ACTIVE",
                (left + right) / 2f,
                cursorY + bannerH * 0.68f,
                textPaint
            )
            cursorY += bannerH + 8f
        } else {
            textPaint.typeface = monoBold
            textPaint.color = COLOR_TEXT_FUTURE
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.textSize = 16f
            canvas.drawText("DECEMBER 2026", left, cursorY + 16f, textPaint)

            textPaint.typeface = monoRegular
            textPaint.color = COLOR_TEXT_DIM
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.textSize = 14f
            canvas.drawText("9H NET / DAY", right, cursorY + 16f, textPaint)
            cursorY += 24f
        }

        val cellGap = 6f
        val cellW = (gridWidth - cellGap * 6f) / 7f

        // Weekday headers MON..SUN
        textPaint.typeface = monoBold
        textPaint.color = COLOR_TEXT_DIM
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 13f
        ExamCountdownCalculator.WEEKDAY_LABELS.forEachIndexed { col, label ->
            val cx = left + col * (cellW + cellGap) + cellW / 2f
            canvas.drawText(label, cx, cursorY + 13f, textPaint)
        }
        cursorY += 20f

        val remainingH = max(120f, BITMAP_HEIGHT - cursorY - 4f)
        val cellH = (remainingH - cellGap * 4f) / 5f
        val radius = 5f

        snapshot.calendarDays.forEach { cell ->
            val slot = ExamCountdownCalculator.DEC_2026_START_COLUMN_INDEX + (cell.dayOfMonth - 1)
            val row = slot / 7
            val col = slot % 7
            val cx = left + col * (cellW + cellGap)
            val cy = cursorY + row * (cellH + cellGap)
            val centerX = cx + cellW / 2f

            rect.set(cx, cy, cx + cellW, cy + cellH)

            when (cell.state) {
                CalendarDayState.PAST -> {
                    fillPaint.color = COLOR_PAST_FILL
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                    strokePaint.color = COLOR_PAST_BORDER
                    strokePaint.strokeWidth = 1.5f
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)

                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_PAST_NUMBER
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.textSize = min(22f, cellH * 0.42f)
                    canvas.drawText(
                        cell.dayOfMonth.toString(),
                        centerX,
                        cy + cellH * 0.62f,
                        textPaint
                    )

                    crossPaint.color = COLOR_CRIMSON_CROSS
                    crossPaint.strokeWidth = 3f
                    val insetX = cellW * 0.16f
                    val insetY = cellH * 0.16f
                    canvas.drawLine(cx + insetX, cy + insetY, cx + cellW - insetX, cy + cellH - insetY, crossPaint)
                    canvas.drawLine(cx + cellW - insetX, cy + insetY, cx + insetX, cy + cellH - insetY, crossPaint)
                }

                CalendarDayState.TODAY -> {
                    fillPaint.color = COLOR_TODAY_FILL
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                    strokePaint.color = COLOR_CRIMSON_HERO
                    strokePaint.strokeWidth = 3f
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)

                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_WHITE
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.textSize = min(21f, cellH * 0.40f)
                    canvas.drawText(
                        cell.dayOfMonth.toString(),
                        centerX,
                        cy + cellH * 0.44f,
                        textPaint
                    )

                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_CRIMSON_HERO
                    textPaint.textSize = min(13f, cellH * 0.25f)
                    canvas.drawText(
                        cell.remainingNetStudyHoursFormatted,
                        centerX,
                        cy + cellH * 0.74f,
                        textPaint
                    )

                    val barInset = cellW * 0.10f
                    val barH = 4.5f
                    val barTop = cy + cellH - barH - 4f
                    val barW = cellW - barInset * 2f

                    fillPaint.color = COLOR_TODAY_PROGRESS_TRACK
                    rect.set(cx + barInset, barTop, cx + barInset + barW, barTop + barH)
                    canvas.drawRoundRect(rect, 2f, 2f, fillPaint)

                    val fillW = barW * cell.elapsedFraction.coerceIn(0.02f, 1f)
                    fillPaint.color = COLOR_CRIMSON_HERO
                    rect.set(cx + barInset, barTop, cx + barInset + fillW, barTop + barH)
                    canvas.drawRoundRect(rect, 2f, 2f, fillPaint)
                }

                CalendarDayState.FUTURE -> {
                    fillPaint.color = COLOR_FUTURE_FILL
                    canvas.drawRoundRect(rect, radius, radius, fillPaint)
                    strokePaint.color = COLOR_FUTURE_BORDER
                    strokePaint.strokeWidth = 1.5f
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)

                    textPaint.typeface = monoBold
                    textPaint.color = COLOR_TEXT_FUTURE
                    textPaint.textAlign = Paint.Align.CENTER
                    textPaint.textSize = min(20f, cellH * 0.39f)
                    canvas.drawText(
                        cell.dayOfMonth.toString(),
                        centerX,
                        cy + cellH * 0.47f,
                        textPaint
                    )

                    textPaint.typeface = monoRegular
                    textPaint.color = COLOR_TEXT_DIM
                    textPaint.textSize = min(13f, cellH * 0.24f)
                    canvas.drawText(
                        cell.remainingNetStudyHoursFormatted,
                        centerX,
                        cy + cellH * 0.80f,
                        textPaint
                    )
                }
            }
        }

        return bitmap
    }

    private val COLOR_PURE_BLACK = Color.parseColor("#000000")
    private val COLOR_WHITE = Color.parseColor("#FFFFFF")
    private val COLOR_CRIMSON_HERO = Color.parseColor("#FF2A2A")
    private val COLOR_CRIMSON_CROSS = Color.parseColor("#CC1111")
    private val COLOR_PAST_FILL = Color.parseColor("#0A0A0A")
    private val COLOR_PAST_BORDER = Color.parseColor("#1F1F1F")
    private val COLOR_PAST_NUMBER = Color.parseColor("#444444")
    private val COLOR_TODAY_FILL = Color.parseColor("#1A0505")
    private val COLOR_TODAY_PROGRESS_TRACK = Color.parseColor("#330A0A")
    private val COLOR_FUTURE_FILL = Color.parseColor("#0D0D0D")
    private val COLOR_FUTURE_BORDER = Color.parseColor("#262626")
    private val COLOR_TEXT_FUTURE = Color.parseColor("#DDDDDD")
    private val COLOR_TEXT_DIM = Color.parseColor("#666666")
}
