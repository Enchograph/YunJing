/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import androidx.core.graphics.ColorUtils
import com.osfans.trime.data.theme.ColorManager
import com.osfans.trime.data.theme.model.TextKeyboard

/**
 * Mozc-style five-way flick guide: center and four direction labels arranged
 * in a cross. The selected direction is highlighted as the finger moves.
 */
class FlickGuideView(context: Context) : View(context) {
    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity
    private val cellSize = 56f * density
    private val gap = 6f * density
    private val padding = 8f * density
    private val corner = 10f * density

    private var labels = TextKeyboard.FlickLabels()
    private var selected: KeyBehavior = KeyBehavior.CLICK

    private fun themeColor(key: String, fallback: Int): Int =
        runCatching { ColorManager.getColor(key) }.getOrDefault(fallback)

    private val panelColor =
        themeColor("key_back_color", 0xFF202124.toInt()).let {
            if (Color.alpha(it) == 0) 0xFF202124.toInt() else ColorUtils.setAlphaComponent(it, 0xF2)
        }
    private val panelBorderColor = ColorUtils.setAlphaComponent(
        themeColor("key_border_color", Color.WHITE),
        0x55,
    )
    private val cellColor = ColorUtils.blendARGB(panelColor, Color.WHITE, 0.12f)
    private val selectedColor = themeColor("hilited_key_back_color", 0xFF3F8CFF.toInt()).let {
        if (Color.alpha(it) == 0) 0xFF3F8CFF.toInt() else it
    }
    private val textColor = themeColor("key_text_color", Color.WHITE)
    private val selectedTextColor = themeColor("hilited_key_text_color", Color.BLACK)

    private val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = panelColor
    }
    private val panelBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        color = panelBorderColor
    }
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = cellColor
    }
    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = selectedColor
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = textColor
    }
    private val selectedTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = selectedTextColor
        typeface = Typeface.DEFAULT_BOLD
    }

    fun setLabels(labels: TextKeyboard.FlickLabels) {
        this.labels = labels
        invalidate()
    }

    fun setSelectedDirection(direction: KeyBehavior) {
        if (selected == direction) return
        selected = direction
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = (padding * 2 + cellSize * 3 + gap * 2).toInt()
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val panel = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(panel, corner, corner, panelPaint)
        canvas.drawRoundRect(panel, corner, corner, panelBorderPaint)

        val centerX = padding + cellSize + gap
        val centerY = padding + cellSize + gap
        drawCell(canvas, "center", labels.center, centerX, centerY, isCenter = true)
        drawCell(canvas, "up", labels.up, centerX, padding)
        drawCell(canvas, "down", labels.down, centerX, padding + (cellSize + gap) * 2)
        drawCell(canvas, "left", labels.left, padding, centerY)
        drawCell(canvas, "right", labels.right, padding + (cellSize + gap) * 2, centerY)
    }

    private fun drawCell(
        canvas: Canvas,
        direction: String,
        rawLabel: String,
        x: Float,
        y: Float,
        isCenter: Boolean = false,
    ) {
        val rect = RectF(x, y, x + cellSize, y + cellSize)
        val selectedCell = when (direction) {
            "center" -> selected !in SWIPE_BEHAVIORS
            "up" -> selected == KeyBehavior.SWIPE_UP
            "down" -> selected == KeyBehavior.SWIPE_DOWN
            "left" -> selected == KeyBehavior.SWIPE_LEFT
            "right" -> selected == KeyBehavior.SWIPE_RIGHT
            else -> false
        }
        canvas.drawRoundRect(rect, corner, corner, if (selectedCell) selectedPaint else cellPaint)

        val label = rawLabel.ifEmpty { "—" }
        val paint = if (selectedCell) selectedTextPaint else textPaint
        paint.textSize = textSizeFor(label, isCenter) * scaledDensity
        val metrics = paint.fontMetrics
        val baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2
        canvas.drawText(label, rect.centerX(), baseline, paint)
    }

    private fun textSizeFor(label: String, isCenter: Boolean): Float {
        val base = if (isCenter) 20f else 15f
        return when {
            label.length <= 2 -> base
            label.length <= 4 -> base * 0.78f
            label.length <= 6 -> base * 0.62f
            else -> base * 0.5f
        }
    }

    private companion object {
        val SWIPE_BEHAVIORS = setOf(
            KeyBehavior.SWIPE_UP,
            KeyBehavior.SWIPE_DOWN,
            KeyBehavior.SWIPE_LEFT,
            KeyBehavior.SWIPE_RIGHT,
        )
    }
}
