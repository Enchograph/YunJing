// SPDX-FileCopyrightText: 2024 Rime community
//
// SPDX-License-Identifier: GPL-3.0-or-later

package com.osfans.trime.ime.bar.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.osfans.trime.data.theme.Theme
import com.osfans.trime.data.theme.ThemeScope
import com.osfans.trime.util.roundedRippleDrawable
import splitties.dimensions.dp
import splitties.views.dsl.constraintlayout.bottomOfParent
import splitties.views.dsl.constraintlayout.centerVertically
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.endOfParent
import splitties.views.dsl.constraintlayout.endToStartOf
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.constraintlayout.startOfParent
import splitties.views.dsl.constraintlayout.topOfParent
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.view
import splitties.views.dsl.core.wrapContent
import splitties.views.gravityCenter

/**
 * The composing row: candidates on the left, a single more button on the
 * right, and the prototype's empty hint when Rime has nothing to show yet.
 */
class CandidateUi(
    override val ctx: Context,
    private val scope: ThemeScope,
    private val compatView: View,
    private val onMore: () -> Unit = {},
) : Ui {
    private val theme: Theme get() = scope.theme

    private fun sideColor(): Int = runCatching { scope.color("cand_side_color") }
        .getOrDefault(scope.colors.commentTextColor)

    val moreButton =
        view(::TextView) {
            text = "›"
            textSize = 17f
            typeface = theme.fonts.candidate
            gravity = gravityCenter
            isClickable = true
            isFocusable = true
            contentDescription = "更多候选"
            setOnClickListener { onMore() }
        }

    private val emptyHint =
        view(::TextView) {
            textSize = 11f
            gravity = Gravity.CENTER_VERTICAL
            isSingleLine = true
            visibility = View.GONE
        }

    private val sideButtons =
        view(::LinearLayout) {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
            add(moreButton, LinearLayout.LayoutParams(dp(30), dp(36)))
        }

    override val root =
        ctx.constraintLayout {
            add(
                sideButtons,
                lParams(wrapContent, matchConstraints) {
                    endOfParent()
                    centerVertically()
                },
            )
            add(
                compatView,
                lParams(matchConstraints, matchConstraints) {
                    startOfParent(dp(12))
                    endToStartOf(sideButtons)
                    topOfParent()
                    bottomOfParent()
                },
            )
            add(
                emptyHint,
                lParams(wrapContent, matchConstraints) {
                    startOfParent(dp(22))
                    endToStartOf(sideButtons)
                    centerVertically()
                },
            )
        }

    init {
        refreshColors()
    }

    /** Shows the prototype's hint while composing with no candidate. */
    fun setEmptyState(
        empty: Boolean,
        prefix: Boolean,
    ) {
        emptyHint.text = if (prefix) "无补全 · 继续击键" else "无候选 · 退格修改"
        emptyHint.visibility = if (empty) View.VISIBLE else View.GONE
    }

    /** Restyles the control after a scheme switch. */
    fun refreshColors() {
        moreButton.setTextColor(sideColor())
        moreButton.background = roundedRippleDrawable(
            scope.colors.hilitedCandidateBackColor,
            ctx.dp(theme.style.candidateCornerRadius),
        )
        emptyHint.setTextColor(scope.colors.commentTextColor)
    }
}
