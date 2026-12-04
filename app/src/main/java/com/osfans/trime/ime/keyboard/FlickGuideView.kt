/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.ViewOutlineProvider
import androidx.core.graphics.ColorUtils
import com.osfans.trime.data.theme.ColorManager
import com.osfans.trime.data.theme.model.TextKeyboard
import splitties.dimensions.dp

/**
 * Mozc-style five-way flick guide: the center plus four directions arranged
 * as a rounded plus. Each cell names the value and its secondary reading;
 * the selected direction is highlighted, an empty one turns invalid.
 */
class FlickGuideView(context: Context) : View(context) {
    private fun sp(value: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP,
        value,
        resources.displayMetrics,
    )

    private var cellWidth = dp(72).toFloat()
    private var cellHeight = dp(50).toFloat()

    private var labels = TextKeyboard.FlickLabels()
    private var selected: KeyBehavior = KeyBehavior.CLICK

    private val outerRadius = dp(13).toFloat()
    private val innerRadius = dp(8).toFloat()
    private val dirInsetX = dp(5).toFloat()
    private val dirInsetY = dp(4).toFloat()
    private val gap = dp(2).toFloat()

    private val nameTypeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private val subTypeface = Typeface.SERIF

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dirPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.LEFT }
    private val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = nameTypeface
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = subTypeface
    }

    private val nameMetrics = Paint.FontMetrics()
    private val subMetrics = Paint.FontMetrics()
    private val dirMetrics = Paint.FontMetrics()

    init {
        // Make the popup's elevation shadow follow the plus instead of its
        // rectangular window bounds.
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(
                view: View,
                outline: Outline,
            ) {
                outline.setPath(plusPath())
            }
        }
    }

    fun setCellSize(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        cellWidth = width
        cellHeight = height
        requestLayout()
        invalidateOutline()
        invalidate()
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
        setMeasuredDimension(
            (cellWidth * 3).toInt(),
            (cellHeight * 3).toInt(),
        )
    }

    /** The rounded plus that clips the five cells, as in the web prototype. */
    private fun plusPath(): Path {
        val w = cellWidth
        val h = cellHeight
        val points = listOf(
            floatArrayOf(w, 0f, 1f), floatArrayOf(2 * w, 0f, 1f),
            floatArrayOf(2 * w, h, 0f), floatArrayOf(3 * w, h, 1f),
            floatArrayOf(3 * w, 2 * h, 1f), floatArrayOf(2 * w, 2 * h, 0f),
            floatArrayOf(2 * w, 3 * h, 1f), floatArrayOf(w, 3 * h, 1f),
            floatArrayOf(w, 2 * h, 0f), floatArrayOf(0f, 2 * h, 1f),
            floatArrayOf(0f, h, 1f), floatArrayOf(w, h, 0f),
        )
        fun cut(
            from: FloatArray,
            toward: FloatArray,
            radius: Float,
        ): FloatArray {
            val dx = toward[0] - from[0]
            val dy = toward[1] - from[1]
            val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
            return floatArrayOf(from[0] + dx / len * radius, from[1] + dy / len * radius)
        }
        val path = Path()
        points.forEachIndexed { index, point ->
            val prev = points[(index + points.size - 1) % points.size]
            val next = points[(index + 1) % points.size]
            val radius = if (point[2] > 0f) outerRadius else innerRadius
            val start = cut(point, prev, radius)
            val end = cut(point, next, radius)
            if (index == 0) {
                path.moveTo(start[0], start[1])
            } else {
                path.lineTo(start[0], start[1])
            }
            path.quadTo(point[0], point[1], end[0], end[1])
        }
        path.close()
        return path
    }

    private fun color(
        key: String,
        fallback: Int,
    ): Int = runCatching { ColorManager.getColor(key) }.getOrDefault(fallback)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val baseBack = color("cross_back_color", color("key_back_color", 0xFF313234.toInt()))
        val baseText = color("cross_text_color", color("key_text_color", 0xFFFFFFFF.toInt()))
        val baseSub = color("cross_sub_color", color("key_symbol_color", 0xFFA1A1AA.toInt()))
        val baseDir = color("cross_dir_color", ColorUtils.setAlphaComponent(baseText, 0x66))
        val emptyBack = color("cross_empty_back_color", 0xFF1B1C1E.toInt())
        val emptyText = color("cross_empty_text_color", 0xFF3A3B3D.toInt())
        val invalidBack = color("cross_invalid_back_color", 0xFF5A3A3C.toInt())
        val invalidText = color("cross_invalid_text_color", 0xFFFFB4A8.toInt())
        val accentBack = color("accent_color", color("hilited_key_back_color", 0xFF4C9FFF.toInt()))
        val accentText = color("accent_ink_color", 0xFFFFFFFF.toInt())
        val accentDir = ColorUtils.setAlphaComponent(accentText, 0x6B)
        val accentSub = ColorUtils.setAlphaComponent(accentText, 0x8F)

        canvas.save()
        canvas.clipPath(plusPath())

        drawCell(
            canvas, 0, cellWidth, cellHeight, labels.center, labels.centerSub,
            baseBack, baseText, baseSub, baseDir,
            emptyBack, emptyText, invalidBack, invalidText, accentBack, accentText, accentDir, accentSub,
        )
        drawCell(
            canvas, 1, cellWidth, 0f, labels.up, labels.upSub,
            baseBack, baseText, baseSub, baseDir,
            emptyBack, emptyText, invalidBack, invalidText, accentBack, accentText, accentDir, accentSub,
        )
        drawCell(
            canvas, 2, 0f, cellHeight, labels.left, labels.leftSub,
            baseBack, baseText, baseSub, baseDir,
            emptyBack, emptyText, invalidBack, invalidText, accentBack, accentText, accentDir, accentSub,
        )
        drawCell(
            canvas, 3, cellWidth * 2, cellHeight, labels.right, labels.rightSub,
            baseBack, baseText, baseSub, baseDir,
            emptyBack, emptyText, invalidBack, invalidText, accentBack, accentText, accentDir, accentSub,
        )
        drawCell(
            canvas, 4, cellWidth, cellHeight * 2, labels.down, labels.downSub,
            baseBack, baseText, baseSub, baseDir,
            emptyBack, emptyText, invalidBack, invalidText, accentBack, accentText, accentDir, accentSub,
        )

        canvas.restore()
    }

    @Suppress("LongParameterList")
    private fun drawCell(
        canvas: Canvas,
        direction: Int,
        x: Float,
        y: Float,
        label: String,
        sub: String,
        baseBack: Int,
        baseText: Int,
        baseSub: Int,
        baseDir: Int,
        emptyBack: Int,
        emptyText: Int,
        invalidBack: Int,
        invalidText: Int,
        accentBack: Int,
        accentText: Int,
        accentDir: Int,
        accentSub: Int,
    ) {
        val isEmpty = label.isEmpty()
        val isSelected = when (direction) {
            0 -> selected !in SWIPE_BEHAVIORS
            1 -> selected == KeyBehavior.SWIPE_UP
            2 -> selected == KeyBehavior.SWIPE_LEFT
            3 -> selected == KeyBehavior.SWIPE_RIGHT
            else -> selected == KeyBehavior.SWIPE_DOWN
        }
        val invalid = isSelected && isEmpty

        val back = when {
            invalid -> invalidBack
            isSelected -> accentBack
            isEmpty -> emptyBack
            else -> baseBack
        }
        val textColor = when {
            invalid -> invalidText
            isSelected -> accentText
            isEmpty -> emptyText
            else -> baseText
        }
        val subColor = when {
            invalid -> invalidText
            isSelected -> accentSub
            else -> baseSub
        }
        val dirColor = when {
            invalid -> invalidText
            isSelected -> accentDir
            isEmpty -> emptyText
            else -> baseDir
        }

        val rect = RectF(x, y, x + cellWidth, y + cellHeight)
        fillPaint.color = back
        canvas.drawRect(rect, fillPaint)

        val glyph = when (direction) {
            0 -> "中"
            1 -> "↑"
            2 -> "←"
            3 -> "→"
            else -> "↓"
        }
        dirPaint.apply {
            color = dirColor
            textSize = sp(8.5f)
            typeface = Typeface.DEFAULT
        }
        dirPaint.getFontMetrics(dirMetrics)
        canvas.drawText(glyph, rect.left + dirInsetX, rect.top + dirInsetY - dirMetrics.ascent, dirPaint)

        val name = if (isEmpty) "—" else label
        val nameSize = if (isEmpty) 14f else nameSizeFor(label)
        namePaint.apply {
            color = textColor
            textSize = sp(nameSize)
        }
        namePaint.getFontMetrics(nameMetrics)
        val nameHeight = nameMetrics.descent - nameMetrics.ascent

        val hasSub = !isEmpty && sub.isNotEmpty()
        subPaint.apply {
            color = subColor
            textSize = sp(9f)
        }
        subPaint.getFontMetrics(subMetrics)
        val subHeight = if (hasSub) subMetrics.descent - subMetrics.ascent else 0f

        val total = nameHeight + if (hasSub) gap + subHeight else 0f
        val top = rect.centerY() - total / 2f
        canvas.drawText(name, rect.centerX(), top - nameMetrics.ascent, namePaint)
        if (hasSub) {
            canvas.drawText(sub, rect.centerX(), top + nameHeight + gap - subMetrics.ascent, subPaint)
        }
    }

    private fun nameSizeFor(label: String): Float = when {
        label.length <= 2 -> 19f
        label.length <= 4 -> 14.5f
        label.length <= 6 -> 12.5f
        else -> 10.5f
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
