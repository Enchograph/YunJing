/*
 * SPDX-FileCopyrightText: 2015 - 2024 Rime community
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.osfans.trime.data.theme

import com.osfans.trime.data.theme.model.GeneralStyle
import com.osfans.trime.data.theme.model.MaybeStringList
import com.osfans.trime.util.yamlMapOf
import com.osfans.trime.util.yamlScalarOf
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.serialization.SerializationException

/**
 * GeneralStyle decode baseline: field-level values from the built-in trime.yaml
 * (golden values taken from the file itself), and graceful fallback to defaults
 * for malformed values (empty / wrong types / unknown enums) in incorrect.yaml.
 */
class GeneralStyleTest :
    BehaviorSpec({
        Given("the built-in trime.yaml") {
            val theme = ThemeTestSupport.decodeBuiltinTheme("trime.yaml")

            When("its style section is decoded") {
                val style = theme.style

                Then("plain scalar values from the file are preserved") {
                    style shouldNotBe null
                    style.autoCaps shouldBe false
                    style.candidatePadding shouldBe 10
                    style.candidateSpacing shouldBe 0f
                    style.candidateTextSize shouldBe 19f
                    style.candidateTextVerticalBias shouldBe 0.5f
                    style.candidateViewHeight shouldBe 48
                    style.commentHeight shouldBe 0
                    style.commentPosition shouldBe GeneralStyle.CommentPosition.RIGHT
                    style.commentTextSize shouldBe 9f
                    style.horizontalGap shouldBe 5
                    style.keyHeight shouldBe 55
                    style.keyLongTextSize shouldBe 15f
                    style.keyTextSize shouldBe 18f
                    style.keyWidth shouldBe 10f
                    style.labelTextSize shouldBe 18f
                    style.keyboardHeight shouldBe 279
                    style.keyboardHeightLand shouldBe 259
                    style.keyboardPaddingRight shouldBe 40
                    style.keyboardPaddingLand shouldBe 16
                }

                Then("fonts declared as a single scalar decode to a single element") {
                    style.candidateFont shouldBe MaybeStringList.Scalar("serif")
                    style.keyFont shouldBe MaybeStringList.Scalar("serif")
                }

                Then("theme header is decoded") {
                    theme.name shouldBe "韵镜"
                }
            }
        }

        Given("a style whose fonts are written in the other supported shapes") {
            val nullFont = ThemeTestSupport.yaml.decodeFromYamlNode<GeneralStyle>(
                ThemeTestSupport.yaml.parseToYamlNode("candidate_font:\n"),
            )
            val listFont = ThemeTestSupport.yaml.decodeFromYamlNode<GeneralStyle>(
                ThemeTestSupport.yaml.parseToYamlNode("candidate_font: [a.ttf, b.ttf]\n"),
            )

            Then("a font without a value decodes to no font instead of failing") {
                nullFont.candidateFont shouldBe MaybeStringList.Empty
            }

            Then("a font declared as a list decodes to a sequence") {
                listFont.candidateFont shouldBe MaybeStringList.Sequence(listOf("a.ttf", "b.ttf"))
            }
        }

        Given("a theme with empty/incorrect style values") {
            Then("malformed values raise serialization exception") {
                shouldThrow<SerializationException> {
                    ThemeTestSupport.decodeThemeFile("src/test/assets/incorrect.yaml")
                }
            }
        }

        Given("an empty style section") {
            val style = ThemeTestSupport.yaml.decodeFromYamlNode<GeneralStyle>(yamlMapOf())

            Then("decode equals the constructor defaults") {
                style shouldBe GeneralStyle()
            }
            Then("decode fills explicit keys but keeps the defaults for the rest") {
                val style =
                    ThemeTestSupport.yaml.decodeFromYamlNode<GeneralStyle>(
                        yamlMapOf(
                            "candidate_text_size" to yamlScalarOf("20"),
                        ),
                    )
                style.candidateTextSize shouldBe 20f
                style.keyHeight shouldBe 0
            }
        }
    })
