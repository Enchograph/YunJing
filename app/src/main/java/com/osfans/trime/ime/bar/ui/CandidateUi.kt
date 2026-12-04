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
import splitties.views.dsl.constraintlayout.centerVertically
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.endOfParent
import splitties.views.dsl.constraintlayout.endToStartOf
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.constraintlayout.startOfParent
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.view
import splitties.views.dsl.core.wrapContent
import splitties.views.gravityCenter

/**
 * The composing row: candidates on the left, and the prototype's three
 * controls on the right — commit first candidate, switch mode, more
 * candidates.
 */
class CandidateUi(
    override val ctx: Context,
    private val scope: ThemeScope,
    private val compatView: View,
    private val onCommitFirst: () -> Unit = {},
    private val onModeSwitch: () -> Unit = {},
    private val onMore: () -> Unit = {},
) : Ui {
    private val theme: Theme get() = scope.theme

    private fun sideColor(): Int = runCatching { scope.color("cand_side_color") }
        .getOrDefault(scope.colors.commentTextColor)

    private fun toolButton(
        text: String,
        textSize: Float,
        contentDescription: String,
        onClick: () -> Unit,
    ): TextView = view(::TextView) {
        this.text = text
        this.textSize = textSize
        typeface = theme.fonts.candidate
        gravity = gravityCenter
        isClickable = true
        isFocusable = true
        this.contentDescription = contentDescription
        setOnClickListener { onClick() }
    }

    val commitButton = toolButton("✓", 17f, "上屏") { onCommitFirst() }

    val modeButton = toolButton("现", 13f, "切换中古 / 现代") { onModeSwitch() }

    val moreButton = toolButton("›", 17f, "更多候选") { onMore() }

    private val separator = view(::View)

    private val sideButtons =
        view(::LinearLayout) {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
            add(commitButton, LinearLayout.LayoutParams(dp(30), dp(36)))
            add(modeButton, LinearLayout.LayoutParams(dp(30), dp(36)))
            add(
                separator,
                LinearLayout.LayoutParams(dp(1), dp(18)).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                },
            )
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
                },
            )
        }

    init {
        refreshColors()
    }

    fun setModeLabel(mode: String) {
        modeButton.text = mode
    }

    /** Restyles the control group after a scheme switch. */
    fun refreshColors() {
        val side = sideColor()
        val ripple = roundedRippleDrawable(
            scope.colors.hilitedCandidateBackColor,
            ctx.dp(theme.style.candidateCornerRadius),
        )
        listOf(commitButton, modeButton, moreButton).forEach {
            it.setTextColor(side)
            it.background = ripple
        }
        modeButton.setTextColor(scope.colors.candidateTextColor)
        separator.setBackgroundColor(scope.colors.candidateSeparatorColor)
    }
}
