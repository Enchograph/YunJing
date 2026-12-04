/*
 * SPDX-FileCopyrightText: 2015 - 2026 Rime community
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.data.theme.model

import com.osfans.trime.util.enum
import kotlinx.serialization.Serializable

@Serializable
data class TextKeyboard(
    val name: String = "",
    val author: String = "",
    val width: Float = 0f,
    val height: Float = 0f,
    val keyboardHeight: Int = 0,
    val keyboardHeightLand: Int = 0,
    val autoHeightIndex: Int = -1,
    val horizontalGap: Int = 0,
    val verticalGap: Int = 0,
    val roundCorner: Float = -1f,
    val keyBorder: Int = -1,
    val columns: Int = 30,
    val asciiMode: Int = 1,
    val resetAsciiMode: Boolean = false,
    val labelTransform: LabelTransform = LabelTransform.NONE,
    val lock: Boolean = false,
    val asciiKeyboard: String = "",
    val landscapeKeyboard: String = "",
    val landscapeSplitPercent: Int = 0,
    val keyTextOffsetX: Float = 0f,
    val keyTextOffsetY: Float = 0f,
    val keySymbolOffsetX: Float = 0f,
    val keySymbolOffsetY: Float = 0f,
    val keyHintOffsetX: Float = 0f,
    val keyHintOffsetY: Float = 0f,
    val keyPressOffsetX: Float = 0f,
    val keyPressOffsetY: Float = 0f,
    val importPreset: String = "",
    val keys: List<TextKey> = emptyList(),
    val faces: List<Face> = emptyList(),
    val faceSwitch: FaceSwitch = FaceSwitch(),
    val flick: Boolean = false,
) {
    enum class LabelTransform {
        NONE,
        UPPERCASE,
    }

    /**
     * A keyboard face is an alternative key layout for the same physical
     * keyboard. Faces share the keyboard's geometry; only [keys] changes.
     */
    @Serializable
    data class Face(
        val name: String = "",
        val keys: List<TextKey> = emptyList(),
    )

    /**
     * How the active face follows the composition. [mode] is a string so
     * themes can opt into future rules without a model change; [INPUT_LENGTH]
     * selects `composition.cursorPos % faceCount`, so moving the caret inside
     * the composition also selects the face for the next insertion.
     */
    @Serializable
    data class FaceSwitch(
        val mode: String = INPUT_LENGTH,
    ) {
        companion object {
            const val INPUT_LENGTH = "input_length"
        }
    }

    @Serializable
    data class FlickLabels(
        val center: String = "",
        val left: String = "",
        val right: String = "",
        val up: String = "",
        val down: String = "",
        val centerSub: String = "",
        val leftSub: String = "",
        val rightSub: String = "",
        val upSub: String = "",
        val downSub: String = "",
        val centerShort: String? = null,
        val leftShort: String? = null,
        val rightShort: String? = null,
        val upShort: String? = null,
        val downShort: String? = null,
    )

    @Serializable
    data class TextKey(
        val width: Float = 0f,
        val height: Float = 0f,
        val roundCorner: Float = -1f,
        val keyBorder: Int = -1,
        /** Continuous side column id; keys sharing it are drawn in one rounded container. */
        val columnStrip: String = "",
        /** Draw the four flick labels around the group name, as the web prototype does. */
        val edgeLabels: Boolean = false,
        /** Draw the center value at the bottom-right corner as well. */
        val edgeCenter: Boolean = true,
        val label: String = "",
        val labelSymbol: String = "",
        val hint: String = "",
        val flickLabels: FlickLabels? = null,
        val sendBindings: Boolean = true,
        val keyTextSize: Float = 0f,
        val symbolTextSize: Float = 0f,
        val keyTextOffsetX: Float = 0f,
        val keyTextOffsetY: Float = 0f,
        val keySymbolOffsetX: Float = 0f,
        val keySymbolOffsetY: Float = 0f,
        val keyHintOffsetX: Float = 0f,
        val keyHintOffsetY: Float = 0f,
        val keyPressOffsetX: Float = 0f,
        val keyPressOffsetY: Float = 0f,
        val keyTextColor: String = "",
        val keyBackColor: String = "",
        val keyBorderColor: String = "",
        val keySymbolColor: String = "",
        val hilitedKeyTextColor: String = "",
        val hilitedKeyBackColor: String = "",
        val hilitedKeyBorderColor: String = "",
        val hilitedKeySymbolColor: String = "",
        val composingKeyTextColor: String = "",
        val composingKeyBackColor: String = "",
        val composingKeyBorderColor: String = "",
        val composingKeySymbolColor: String = "",
        @Serializable(with = LenientStringListSerializer::class)
        val popup: List<String> = emptyList(),
        // behaviors
        val click: KeyActionToken? = null,
        val doubleClick: KeyActionToken? = null,
        val lazyDoubleClick: KeyActionToken? = null,
        val longClick: KeyActionToken? = null,
        val swipeUp: KeyActionToken? = null,
        val swipeDown: KeyActionToken? = null,
        val swipeLeft: KeyActionToken? = null,
        val swipeRight: KeyActionToken? = null,
        val composing: KeyActionToken? = null,
        val hasMenu: KeyActionToken? = null,
        val paging: KeyActionToken? = null,
        val combo: KeyActionToken? = null,
        val ascii: KeyActionToken? = null,
    ) {
        companion object {
            val DEFAULTS = TextKey()
        }
    }

    companion object {
        val DEFAULTS = TextKeyboard()
    }
}
