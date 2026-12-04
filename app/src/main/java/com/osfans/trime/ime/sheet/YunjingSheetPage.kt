/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.ime.sheet

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.osfans.trime.daemon.RimeConnection
import com.osfans.trime.daemon.launchOnReady
import com.osfans.trime.data.theme.Theme
import com.osfans.trime.data.theme.ThemeScope
import com.osfans.trime.ime.core.TrimeInputMethodService
import com.osfans.trime.ime.page.InputNavigator
import com.osfans.trime.ime.page.InputPage
import com.osfans.trime.ime.page.InputRoute
import com.osfans.trime.ime.page.PageRetention
import com.osfans.trime.util.roundedRippleDrawable
import kotlinx.coroutines.launch
import org.kodein.di.DI
import org.kodein.di.instance
import splitties.dimensions.dp
import splitties.views.dsl.core.add

/**
 * The bottom sheet of the web prototype: punctuation, numbers and emoji on a
 * six-column grid. It replaces the whole board so the keyboard underneath is
 * not reachable while it is open.
 */
class YunjingSheetPage(
    di: DI,
    initialTab: String,
) : InputPage(di) {
    private val service: TrimeInputMethodService by instance()
    private val rime: RimeConnection by instance()
    private val scope: ThemeScope by instance()
    private val navigator: InputNavigator by instance()
    private val theme: Theme get() = scope.theme

    private fun px(value: Int): Int = context.dp(value)

    private val initial = when (initialTab) {
        "numbers", "emoji", "help" -> initialTab
        else -> "symbols"
    }

    override val route: InputRoute = InputRoute.Sheet(initial)

    override val showsBar: Boolean get() = false

    override val fullBleed: Boolean get() = true

    override val retention: PageRetention get() = PageRetention.Recreate

    private var currentTab = initial

    private lateinit var root: LinearLayout
    private lateinit var titleView: TextView
    private lateinit var closeButton: TextView
    private lateinit var tabsRow: LinearLayout
    private lateinit var grid: RecyclerView
    private lateinit var helpScroll: ScrollView
    private val tabButtons = linkedMapOf<String, TextView>()

    private val adapter = SheetAdapter()

    override fun contentView(): View {
        root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(8))
        }
        titleView = TextView(context).apply {
            typeface = Typeface.create(theme.fonts.candidate, Typeface.BOLD)
            textSize = 17f
            letterSpacing = 0.06f
            gravity = Gravity.CENTER_VERTICAL
        }
        closeButton = TextView(context).apply {
            text = "✕"
            textSize = 15f
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "关闭"
            setOnClickListener { close() }
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(44)
            add(
                titleView,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
            add(closeButton, LinearLayout.LayoutParams(dp(26), dp(26)))
        }
        tabsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        grid = RecyclerView(context).apply {
            layoutManager = GridLayoutManager(context, 6)
            adapter = this@YunjingSheetPage.adapter
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
        }
        helpScroll = ScrollView(context).apply {
            isFillViewport = true
            visibility = View.GONE
            isVerticalScrollBarEnabled = false
        }

        root.addView(header, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(
            tabsRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(32)).apply {
                topMargin = px(10)
                bottomMargin = px(8)
            },
        )
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(helpScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        buildHelp()

        buildTabs()
        selectTab(currentTab)
        applyColors()
        return root
    }

    private fun buildHelp() {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, px(4), 0, px(16))
        }

        fun heading(text: String) {
            content.addView(
                TextView(context).apply {
                    this.text = text
                    textSize = 11f
                    letterSpacing = 0.12f
                    setTextColor(accentColor())
                    setPadding(0, px(14), 0, px(6))
                },
            )
        }

        fun body(text: String) {
            content.addView(
                TextView(context).apply {
                    this.text = text
                    textSize = 12f
                    setLineSpacing(0f, 1.3f)
                    setTextColor(scope.colors.commentTextColor)
                },
            )
        }

        heading("五向十字")
        body("静置时，十二键只显示组名。按住任意键，会以原键位为中心展开五格；中格就是原键位。按住后滑向某一格，松手上屏。滑回中心可以取消方向。")
        content.addView(crossDiagram())
        heading("三击成字")
        body("① 声母 · 中古按幫/端/知/精/莊等代表声母分组；现代按发音部位标注。\n② 介音 + 韵腹 · 键为介音类，方向为韵腹。\n③ 韵尾 + 声调 · 键为韵尾组，方向为声调。")
        heading("两种模式")
        body("现代：用普通话读音输入，候选显示拼音与声调。\n中古：按《广韵》声韵调输入，预编辑显示 IPA。")
        heading("同一套键位")
        body("底栏地球键或候选栏右侧的「现 / 古」可切换中古音与现代汉语；键位不动，两种读法互为镜像。")

        helpScroll.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
    }

    private fun crossDiagram(): View {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, px(10), 0, px(4))
        }
        val rows = listOf(
            listOf("", "上", ""),
            listOf("左", "中", "右"),
            listOf("", "下", ""),
        )
        rows.forEach { labels ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_HORIZONTAL
            }
            labels.forEach { label ->
                val cell = TextView(context).apply {
                    text = label
                    textSize = 11f
                    gravity = Gravity.CENTER
                    if (label == "中") {
                        setTextColor(accentColor())
                        background = GradientDrawable().apply {
                            setColor(activeBackColor())
                            setStroke(px(1), accentColor())
                            cornerRadius = px(6).toFloat()
                        }
                    } else if (label.isNotEmpty()) {
                        setTextColor(scope.colors.keyTextColor)
                        background = GradientDrawable().apply {
                            setColor(scope.colors.keyBackColor)
                            cornerRadius = px(6).toFloat()
                        }
                    }
                }
                row.addView(
                    cell,
                    LinearLayout.LayoutParams(
                        if (label.isEmpty()) px(46) else px(58),
                        if (label.isEmpty()) px(40) else px(46),
                    ).apply {
                        setMargins(px(1), px(1), px(1), px(1))
                    },
                )
            }
            wrapper.addView(row)
        }
        return wrapper
    }

    private fun accentColor(): Int = runCatching { scope.color("accent_color") }
        .getOrDefault(scope.colors.hilitedCandidateTextColor)

    private fun activeBackColor(): Int = runCatching { scope.color("mode_key_back_color") }
        .getOrDefault(scope.colors.hilitedCandidateBackColor)

    private fun buildTabs() {
        tabsRow.removeAllViews()
        tabButtons.clear()
        listOf("symbols" to "标点", "numbers" to "数字").forEach { (tab, label) ->
            val button = TextView(context).apply {
                text = label
                textSize = 10.5f
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setPadding(dp(11), 0, dp(11), 0)
                setOnClickListener { selectTab(tab) }
            }
            tabButtons[tab] = button
            tabsRow.addView(
                button,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, px(26)).apply {
                    marginEnd = px(5)
                },
            )
        }
    }

    private fun selectTab(tab: String) {
        currentTab = tab
        val help = tab == "help"
        titleView.text = when (tab) {
            "emoji" -> "表情"
            "help" -> "怎么输入"
            else -> "符号"
        }
        tabsRow.visibility = if (tab == "emoji" || help) View.GONE else View.VISIBLE
        grid.visibility = if (help) View.GONE else View.VISIBLE
        helpScroll.visibility = if (help) View.VISIBLE else View.GONE
        if (!help) adapter.submit(itemsFor(tab))
        applyTabStyles()
    }

    private fun itemsFor(tab: String): List<String> = when (tab) {
        "numbers" -> NUMBERS
        "emoji" -> EMOJIS
        else -> SYMBOLS
    }

    private fun applyTabStyles() {
        val activeBack = runCatching { scope.color("mode_key_back_color") }
            .getOrDefault(scope.colors.hilitedCandidateBackColor)
        val inactiveBack = runCatching { scope.color("sheet_tab_back_color") }
            .getOrDefault(scope.colors.offKeyBackColor)
        val accent = runCatching { scope.color("accent_color") }
            .getOrDefault(scope.colors.hilitedCandidateTextColor)
        tabButtons.forEach { (tab, button) ->
            val active = tab == currentTab
            button.setTextColor(if (active) accent else scope.colors.commentTextColor)
            button.background = GradientDrawable().apply {
                setColor(if (active) activeBack else inactiveBack)
                cornerRadius = px(7).toFloat()
            }
        }
    }

    private fun applyColors() {
        val sheetColor = runCatching { scope.color("liquid_keyboard_background") }
            .getOrDefault(scope.colors.liquidKeyboardBackground)
        root.background = GradientDrawable().apply {
            setColor(sheetColor)
            val radius = px(18).toFloat()
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }
        titleView.setTextColor(scope.colors.candidateTextColor)
        closeButton.setTextColor(scope.colors.commentTextColor)
        val line = runCatching { scope.color("preedit_border_color") }
            .getOrDefault(scope.colors.commentTextColor)
        closeButton.background = GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(px(1), line)
            cornerRadius = px(13).toFloat()
        }
        applyTabStyles()
        adapter.notifyDataSetChanged()
    }

    override fun refreshColors() {
        if (!::root.isInitialized) return
        applyColors()
        helpScroll.removeAllViews()
        buildHelp()
    }

    private fun close() {
        navigator.resetTo(InputRoute.Keyboard)
    }

    private fun pick(text: String) {
        rime.launchOnReady { api ->
            service.lifecycleScope.launch {
                if (api.statusCached.isComposing) {
                    api.selectCandidate(0, global = true)
                }
                service.commitText(text)
                navigator.resetTo(InputRoute.Keyboard)
            }
        }
    }

    private inner class SheetAdapter : RecyclerView.Adapter<SheetAdapter.Holder>() {
        private var items: List<String> = emptyList()

        fun submit(newItems: List<String>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): Holder {
            val text = TextView(context).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                isClickable = true
                isFocusable = true
            }
            text.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                px(38),
            ).apply {
                setMargins(px(3), px(3), px(3), px(3))
            }
            return Holder(text)
        }

        override fun onBindViewHolder(
            holder: Holder,
            position: Int,
        ) {
            val item = items[position]
            val emoji = currentTab == "emoji"
            holder.text.apply {
                text = item
                textSize = if (emoji) 21f else 16f
                typeface = if (emoji) Typeface.DEFAULT else theme.fonts.candidate
                setTextColor(scope.colors.keyTextColor)
                background = roundedRippleDrawable(
                    scope.colors.hilitedKeyBackColor,
                    dp(8).toFloat(),
                    runCatching { scope.color("symbol_key_back_color") }
                        .getOrDefault(scope.colors.keyBackColor),
                )
                setOnClickListener { pick(item) }
                contentDescription = item
            }
        }

        override fun getItemCount(): Int = items.size

        inner class Holder(val text: TextView) : RecyclerView.ViewHolder(text)
    }

    private companion object {
        val SYMBOLS = listOf(
            "，", "。", "、", "；", "：", "？", "！", "“", "”", "‘", "’", "（",
            "）", "《", "》", "〈", "〉", "…", "—", "～", "·", "「", "」", "『", "』", "【", "】", "￥",
        )
        val NUMBERS = listOf(
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "0",
            "+", "-", "*", "/", "=", "%", ".", ",", ":", ";", "(", ")", "[", "]", "{", "}", "¥", "$",
        )
        val EMOJIS = listOf(
            "😀", "😃", "😄", "😁", "😆", "😅",
            "😂", "🤣", "😊", "😇", "🙂", "🙃",
            "😉", "😍", "🥰", "😘", "😋", "😎",
            "🤓", "🤔", "🤭", "🤫", "😐", "🙄",
            "😴", "😢", "😭", "😤", "😡", "🥺",
            "😱", "😳", "🤗", "👍", "👏", "🙏",
        )
    }
}
