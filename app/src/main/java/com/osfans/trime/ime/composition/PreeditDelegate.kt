/*
 * SPDX-FileCopyrightText: 2015 - 2025 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.composition

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.ContextThemeWrapper
import android.view.View
import androidx.annotation.ColorInt
import com.osfans.trime.core.CompositionProto
import com.osfans.trime.daemon.RimeConnection
import com.osfans.trime.daemon.launchOnReady
import com.osfans.trime.data.theme.Theme
import com.osfans.trime.data.theme.ThemeScope
import com.osfans.trime.ime.broadcast.InputBroadcastReceiver
import com.osfans.trime.ime.core.TouchEventReceiverWindow
import com.osfans.trime.ime.keyboard.KeyboardPage
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance
import splitties.dimensions.dp
import splitties.views.horizontalPadding
import splitties.views.verticalPadding

class PreeditDelegate(override val di: DI) :
    DIAware,
    InputBroadcastReceiver {

    private val context: ContextThemeWrapper by instance()
    private val scope: ThemeScope by instance()
    private val rime: RimeConnection by instance()

    private val theme: Theme
        get() = scope.theme

    /** Applies the text-background styling; re-applied on scheme refreshes. */
    private fun setupPreeditBackground(view: View) {
        val borderColor = theme.preedit.borderColor
            .takeIf { it.isNotEmpty() }
            ?.let { runCatching { scope.color(it) }.getOrNull() }
            ?: scope.colors.borderColor
        view.background = PreeditBackgroundDrawable(
            fillColor = scope.colors.textBackColor,
            borderColor = borderColor,
            borderPx = view.dp(theme.preedit.border),
            startRadius = view.dp(theme.preedit.topStartRadius),
            endRadius = view.dp(theme.preedit.topEndRadius),
            ltr = view.layoutDirection != View.LAYOUT_DIRECTION_RTL,
        )
    }

    val ui =
        PreeditUi(
            context,
            scope,
            setupPreeditView = {
                setupPreeditBackground(this)
                horizontalPadding = dp(theme.preedit.horizontalPadding)
                verticalPadding = dp(theme.preedit.verticalPadding)
                minimumHeight = dp(theme.preedit.height)
            },
            onMoveCursor = { pos -> rime.launchOnReady { it.moveCursorPos(pos) } },
        ).apply {
            root.alpha = theme.preedit.alpha
            root.visibility = View.INVISIBLE
        }

    /**
     * Fill with the top corners rounded and a top + trailing edge line,
     * matching the web prototype's floating preedit chip.
     */
    private class PreeditBackgroundDrawable(
        @ColorInt private val fillColor: Int,
        @ColorInt private val borderColor: Int,
        private val borderPx: Int,
        private val startRadius: Float,
        private val endRadius: Float,
        private val ltr: Boolean,
    ) : Drawable() {
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = borderColor
        }
        private val path = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            val leftRadius = if (ltr) startRadius else endRadius
            val rightRadius = if (ltr) endRadius else startRadius

            path.reset()
            path.moveTo(0f, h)
            path.lineTo(0f, leftRadius)
            path.quadTo(0f, 0f, leftRadius, 0f)
            path.lineTo(w - rightRadius, 0f)
            path.quadTo(w, 0f, w, rightRadius)
            path.lineTo(w, h)
            path.close()

            canvas.save()
            canvas.translate(b.left.toFloat(), b.top.toFloat())
            canvas.drawPath(path, fillPaint)
            if (borderPx > 0) {
                val edge = borderPx.toFloat()
                canvas.drawRect(0f, 0f, w, edge, borderPaint)
                if (ltr) {
                    canvas.drawRect(w - edge, 0f, w, h, borderPaint)
                } else {
                    canvas.drawRect(0f, 0f, edge, h, borderPaint)
                }
            }
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) {
            fillPaint.alpha = alpha
            borderPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            fillPaint.colorFilter = colorFilter
            borderPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /** Restyles the text and its background after a scheme switch. */
    fun refreshColors() {
        ui.refreshColors()
        setupPreeditBackground(ui.preedit)
    }

    private val touchEventReceiverWindow = TouchEventReceiverWindow(ui.root)

    /**
     * Re-anchors the preedit touch receiver after the view has been moved,
     * for example while dragging the floating keyboard.
     */
    fun updateTouchWindowPosition() {
        if (ui.root.isAttachedToWindow && ui.root.visibility == View.VISIBLE) {
            touchEventReceiverWindow.show()
        }
    }

    override fun onCompositionUpdate(data: CompositionProto) {
        val formatted =
            data.preedit?.let { raw ->
                runCatching { KeyboardPage.currentKeyboard.formatPreedit(raw, data.cursorPos) }.getOrNull()
            }
        val shown =
            if (formatted != null) {
                data.copy(
                    preedit = formatted.text,
                    cursorPos = formatted.cursorPos,
                    selStart = 0,
                    selEnd = formatted.text.length,
                )
            } else {
                data
            }
        ui.preedit.cursorPositionMapper =
            formatted?.let { format -> { offset: Int -> format.rawBytePosition(offset) } }
        ui.update(shown)
        ui.root.visibility = if (ui.visible) View.VISIBLE else View.INVISIBLE
        if (data.length > 0) {
            touchEventReceiverWindow.show()
        } else {
            touchEventReceiverWindow.dismiss()
        }
    }
}
