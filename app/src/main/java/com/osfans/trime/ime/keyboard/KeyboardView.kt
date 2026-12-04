/*
 * SPDX-FileCopyrightText: 2015 - 2025 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.widget.FrameLayout
import androidx.core.view.children
import com.osfans.trime.data.prefs.AppPrefs
import com.osfans.trime.data.theme.ColorManager
import com.osfans.trime.data.theme.Theme
import com.osfans.trime.ime.broadcast.EnterKeyDisplayDelegate
import com.osfans.trime.ime.core.TrimeInputMethodService
import com.osfans.trime.ime.popup.PopupDelegate
import splitties.dimensions.dp

// TODO: move layout calculation responsibilities from Keyboard to KeyboardView using ConstraintLayout
@SuppressLint("ViewConstructor")
class KeyboardView(
    context: Context,
    private val theme: Theme,
    private val keyboard: Keyboard,
    val popup: PopupDelegate,
    val service: TrimeInputMethodService,
    private val keyboardActionListener: KeyboardActionListener,
    private val enterKeyDisplay: EnterKeyDisplayDelegate,
) : FrameLayout(context) {

    private val keys get() = keyboard.keys

    private val flickGuidePopup by lazy { FlickGuidePopup(this, context) }

    fun showFlickGuide(key: Key) {
        key.flickLabels?.let {
            flickGuidePopup.show(
                key,
                it,
                (key.width - keyboard.horizontalGap).coerceAtLeast(1).toFloat(),
                (key.height - keyboard.verticalGap).coerceAtLeast(1).toFloat(),
            )
        }
    }

    fun updateFlickGuide(direction: KeyBehavior) {
        flickGuidePopup.update(direction)
    }

    fun hideFlickGuide() {
        flickGuidePopup.dismiss()
    }

    internal val labelEnter: String
        get() = enterKeyDisplay.keyLabel
    internal val keyTextSize = theme.style.keyTextSize
    internal val keyLongTextSize = theme.style.keyLongTextSize.takeIf { it > 0 } ?: keyTextSize
    internal val symbolTextSize = theme.style.symbolTextSize.takeIf { it > 0 } ?: keyTextSize
    internal val popupOnKeyPress by AppPrefs.defaultInstance().keyboard.popupOnKeyPress
    internal val hookShiftArrow: Boolean by AppPrefs.defaultInstance().keyboard.hookShiftArrow
    internal val hideKeySymbol: Boolean by AppPrefs.defaultInstance().keyboard.hideKeySymbol
    internal val hideKeyHint: Boolean by AppPrefs.defaultInstance().keyboard.hideKeyHint

    init {
        setWillNotDraw(false)
        buildKeyViews()
    }

    private fun buildKeyViews() {
        removeAllViews()

        keys.forEachIndexed { index, key ->
            val keyView = createKeyView(index, key)
            addView(keyView)
        }
    }

    /** Rebuilds the child views after the keyboard switched to another face. */
    fun rebuildKeyViews() {
        hideFlickGuide()
        buildKeyViews()
        updateGestureExclusion()
    }

    override fun onLayout(
        changed: Boolean,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
    ) {
        super.onLayout(changed, left, top, right, bottom)
        updateGestureExclusion()
    }

    /**
     * Flick keys use the four edge directions, so the keyboard must not let
     * the system back/home edge gestures consume them. Registration is
     * per-key; Android clamps the list to its own exclusion budget.
     */
    private fun updateGestureExclusion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects =
                if (keyboard.isFlick) {
                    keys.map {
                        Rect(
                            it.x - it.extraWidthLeft,
                            it.y,
                            it.x + it.width + it.extraWidthRight,
                            it.y + it.height,
                        )
                    }
                } else {
                    emptyList()
                }
        }
    }

    private fun createKeyView(index: Int, key: Key): KeyView = KeyView(context, theme, key, keyboard, this, keyboardActionListener).apply {
        id = index

        val totalWidth = key.width + key.extraWidthLeft + key.extraWidthRight
        layoutParams = LayoutParams(totalWidth, key.height)

        translationX = (key.x - key.extraWidthLeft).toFloat()
        translationY = key.y.toFloat()

        setPadding(
            keyboard.horizontalGap / 2 + key.extraWidthLeft,
            keyboard.verticalGap / 2,
            keyboard.horizontalGap / 2 + key.extraWidthRight,
            keyboard.verticalGap / 2,
        )
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val fullWidth = keyboard.minWidth + paddingLeft + paddingRight
        val fullHeight = keyboard.height + paddingTop + paddingBottom

        val measuredWidth = minOf(
            MeasureSpec.getSize(widthMeasureSpec),
            fullWidth,
        )

        measureChildren(widthMeasureSpec, heightMeasureSpec)
        setMeasuredDimension(measuredWidth, fullHeight)
    }

    private val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawColumnStrips(canvas)
    }

    /**
     * Draws each continuous side column (the tall punctuation strip) as one
     * rounded container behind its keys. The keys themselves skip their own
     * background, so the gaps between rows do not cut the column apart.
     */
    private fun drawColumnStrips(canvas: Canvas) {
        if (!keyboard.isFlick) return
        val strips = keys.filter { it.columnStrip.isNotEmpty() }.groupBy { it.columnStrip }
        if (strips.isEmpty()) return

        stripPaint.color = runCatching { ColorManager.getColor("side_key_back_color") }
            .recoverCatching { ColorManager.getColor("key_back_color") }
            .getOrDefault(0xFF242527.toInt())
        val radius = dp(keyboard.roundCorner)
        val hInset = keyboard.horizontalGap / 2f
        val vInset = keyboard.verticalGap / 2f

        for (group in strips.values) {
            val left = group.minOf { it.x } + hInset
            val right = group.maxOf { it.x + it.width } - hInset
            val top = group.minOf { it.y } + vInset
            val bottom = group.maxOf { it.y + it.height } - vInset
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, stripPaint)
        }
    }

    fun invalidateAllKeys() {
        children.forEach { it.invalidate() }
    }

    fun invalidateKeyByIndex(index: Int) {
        getChildAt(index)?.invalidate()
    }

    val isCapsOn: Boolean
        get() = keyboard.mShiftKey?.isOn == true

    fun onDetach() {
        hideFlickGuide()
        popup.dismissAll()
    }
}
