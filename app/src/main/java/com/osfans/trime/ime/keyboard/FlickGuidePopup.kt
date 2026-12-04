/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.keyboard

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.View.MeasureSpec
import android.widget.PopupWindow
import com.osfans.trime.data.theme.model.TextKeyboard

/**
 * Anchors the cross flick guide above the pressed key. The popup is
 * non-touchable so the pointer keeps reaching the underlying key view.
 */
class FlickGuidePopup(
    private val anchor: View,
    context: Context,
) {
    private val guide = FlickGuideView(context)
    private val density = context.resources.displayMetrics.density

    private val popup =
        PopupWindow(guide, View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED, false).apply {
            isTouchable = false
            isFocusable = false
            isOutsideTouchable = false
            setBackgroundDrawable(null)
            setClippingEnabled(false)
            inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                elevation = 12f * density
            }
        }

    private var shown = false

    fun show(key: Key, labels: TextKeyboard.FlickLabels) {
        if (labels.center.isEmpty() &&
            labels.up.isEmpty() &&
            labels.down.isEmpty() &&
            labels.left.isEmpty() &&
            labels.right.isEmpty()
        ) {
            return
        }

        guide.setLabels(labels)
        guide.setSelectedDirection(KeyBehavior.CLICK)
        guide.measure(
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )

        val width = guide.measuredWidth
        val height = guide.measuredHeight
        val location = IntArray(2)
        anchor.getLocationOnScreen(location)
        val keyCenterX = location[0] + key.x + (key.width + key.extraWidthLeft + key.extraWidthRight) / 2
        val keyTop = location[1] + key.y
        val margin = (8 * density).toInt()
        var x = keyCenterX - width / 2
        var y = keyTop - height - margin

        val metrics = anchor.resources.displayMetrics
        x = x.coerceIn(0, (metrics.widthPixels - width).coerceAtLeast(0))
        y = y.coerceAtLeast(0)

        popup.width = width
        popup.height = height
        try {
            if (shown) {
                popup.update(x, y, width, height)
            } else {
                popup.showAtLocation(anchor, Gravity.TOP or Gravity.LEFT, x, y)
                shown = true
            }
        } catch (_: Exception) {
            shown = false
        }
    }

    fun update(direction: KeyBehavior) {
        guide.setSelectedDirection(direction)
    }

    fun dismiss() {
        if (!shown) return
        runCatching { popup.dismiss() }
        shown = false
    }
}
