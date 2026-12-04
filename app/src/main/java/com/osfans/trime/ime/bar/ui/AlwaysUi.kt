/*
 * SPDX-FileCopyrightText: 2015 - 2025 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.bar.ui

import android.content.Context
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ViewAnimator
import androidx.annotation.DrawableRes
import androidx.constraintlayout.widget.ConstraintLayout
import com.osfans.trime.R
import com.osfans.trime.data.theme.Theme
import com.osfans.trime.data.theme.ThemeScope
import com.osfans.trime.data.theme.model.ToolBar
import splitties.dimensions.dp
import splitties.views.dsl.constraintlayout.centerInParent
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.view
import timber.log.Timber

/**
 * The idle bar: one evenly spaced toolbar row, as in the web prototype.
 * While composing it is replaced by the candidate row.
 */
class AlwaysUi(
    override val ctx: Context,
    private val scope: ThemeScope,
    private val onButtonClick: ((String) -> Unit)? = null,
) : Ui {
    private val theme: Theme get() = scope.theme

    enum class State {
        Toolbar,
        Clipboard,
        InlineSuggestion,
    }

    var currentState = State.Toolbar
        private set

    private fun toolButton(
        buttonConfig: ToolBar.Button?,
        @DrawableRes icon: Int = 0,
    ): ToolButton = if (buttonConfig != null) {
        ToolButton(ctx, buttonConfig, scope).apply {
            setOnClickListener { onButtonClick?.invoke(buttonConfig.action) }
            val longPressAction = buttonConfig.longPressAction
            if (longPressAction.isNotEmpty()) {
                setOnLongClickListener {
                    onButtonClick?.invoke(longPressAction)
                    true
                }
            }
        }
    } else {
        ToolButton(ctx, icon, scope).apply {
            setOnClickListener { onButtonClick?.invoke("") }
        }
    }

    val clipboardUi = ClipboardSuggestionUi(ctx, scope)

    val inlineSuggestionsUi = InlineSuggestionsUi(ctx)

    val hideKeyboardButton = ToolButton(ctx, R.drawable.ic_baseline_expand_more_24, scope)

    val floatingToggleButton = ToolButton(ctx, R.drawable.ic_baseline_picture_in_picture_alt_24, scope)

    private val toolbarButtons: List<ToolButton> = buildList {
        theme.toolBar.primaryButton?.let { add(toolButton(it)) }
        theme.toolBar.buttons.forEach { add(toolButton(it)) }
    }

    private val toolbarRow =
        view(::LinearLayout) {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
            (toolbarButtons + hideKeyboardButton).forEach { button ->
                val cell = view(::FrameLayout) {
                    add(
                        button,
                        FrameLayout.LayoutParams(dp(48), dp(48)).apply {
                            gravity = Gravity.CENTER
                        },
                    )
                }
                add(
                    cell,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
                )
            }
        }

    private val animator =
        ViewAnimator(ctx).apply {
            add(toolbarRow, lParams(matchParent, matchParent))
            add(clipboardUi.root, lParams(matchParent, matchParent))
            add(inlineSuggestionsUi.root, lParams(matchParent, matchParent))
        }

    override val root: ConstraintLayout = constraintLayout {
        add(
            animator,
            lParams(matchParent, matchParent) {
                centerInParent()
            },
        )
    }

    fun updateButtonsStyle(option: String, enabled: Boolean) {
        toolbarButtons.forEach { it.updateStyle(option, enabled) }
        hideKeyboardButton.updateStyle(option, enabled)
    }

    fun toggleOptions(): Set<String> = buildSet {
        toolbarButtons.forEach { it.option?.let(::add) }
        hideKeyboardButton.option?.let(::add)
    }

    fun updateState(state: State) {
        Timber.d("Switch always ui to $state")
        animator.displayedChild = state.ordinal
        currentState = state
    }

    /** Restyles the toolbar area after a scheme switch. */
    fun refreshColors() {
        hideKeyboardButton.refreshColors()
        floatingToggleButton.refreshColors()
        toolbarButtons.forEach { it.refreshColors() }
        clipboardUi.refreshColors()
    }

    /**
     * The toggle stays available programmatically; the prototype toolbar
     * itself no longer carries a floating button.
     */
    fun setFloatingActive(active: Boolean) {
        floatingToggleButton.apply {
            setIcon(
                if (active) {
                    R.drawable.ic_baseline_dock_to_bottom_24
                } else {
                    R.drawable.ic_baseline_picture_in_picture_alt_24
                },
            )
            contentDescription =
                ctx.getString(
                    if (active) R.string.floating_keyboard_dock else R.string.floating_keyboard_float,
                )
        }
    }
}
