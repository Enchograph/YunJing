/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.keyboard

import android.content.Context
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewTreeObserver
import android.widget.PopupWindow
import com.osfans.trime.data.theme.model.TextKeyboard
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Anchors the cross flick guide on the pressed key. The popup is
 * non-touchable so the pointer keeps reaching the underlying key view.
 *
 * The window is placed from the key view's real location on screen and then
 * corrected once after layout: popup windows do not share the IME window's
 * coordinate origin, and the delta differs with system bars and split screen.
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
    private var targetCenterX = 0f
    private var targetCenterY = 0f
    private var popupX = 0
    private var popupY = 0

    fun show(
        key: Key,
        labels: TextKeyboard.FlickLabels,
        keyView: View?,
        cellWidth: Float,
        cellHeight: Float,
    ) {
        if (labels.center.isEmpty() &&
            labels.up.isEmpty() &&
            labels.down.isEmpty() &&
            labels.left.isEmpty() &&
            labels.right.isEmpty()
        ) {
            return
        }

        guide.setCellSize(cellWidth, cellHeight)
        guide.setLabels(labels)
        guide.setSelectedDirection(KeyBehavior.CLICK)
        guide.measure(
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
        )

        val width = guide.measuredWidth
        val height = guide.measuredHeight
        val location = IntArray(2)
        if (keyView != null) {
            keyView.getLocationOnScreen(location)
            targetCenterX = location[0] + keyView.width / 2f
            targetCenterY = location[1] + keyView.height / 2f
        } else {
            anchor.getLocationOnScreen(location)
            targetCenterX = location[0] + key.x + key.width / 2f
            targetCenterY = location[1] + key.y + key.height / 2f
        }

        popupX = (targetCenterX - width / 2f).roundToInt()
        popupY = (targetCenterY - height / 2f).roundToInt()
        popup.width = width
        popup.height = height
        try {
            if (shown) {
                popup.update(popupX, popupY, width, height)
            } else {
                popup.showAtLocation(anchor, Gravity.TOP or Gravity.LEFT, popupX, popupY)
                shown = true
            }
        } catch (_: Exception) {
            shown = false
        }
        guide.viewTreeObserver.addOnGlobalLayoutListener(
            object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    guide.viewTreeObserver.removeOnGlobalLayoutListener(this)
                    correctPosition()
                }
            },
        )
    }

    /**
     * Moves the already laid out popup by the offset between the key view's
     * screen centre and the guide's screen centre. One correction is enough:
     * the window origin offset is constant for this popup.
     */
    private fun correctPosition() {
        if (!shown) return
        val location = IntArray(2)
        guide.getLocationOnScreen(location)
        val actualCenterX = location[0] + guide.width / 2f
        val actualCenterY = location[1] + guide.height / 2f
        val dx = (targetCenterX - actualCenterX).roundToInt()
        val dy = (targetCenterY - actualCenterY).roundToInt()
        if (abs(dx) > 1 || abs(dy) > 1) {
            popupX += dx
            popupY += dy
            popup.update(popupX, popupY, guide.width, guide.height)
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
