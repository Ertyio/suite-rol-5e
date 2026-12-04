// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class TextRulesTest {
    private fun errorsOf(block: TextRules.Checker.() -> Unit): List<FieldError> =
        assertFailsWith<InvalidFields> { TextRules.validate(block) }.errors

    @Test
    fun `a required text is trimmed`() {
        assertEquals("Elira", TextRules.validate { required("name", "  Elira ", TextRules.NAME_MAX) })
    }

    @Test
    fun `an empty or blank required text is refused`() {
        assertEquals(
            listOf(FieldError("name", FieldErrorCode.REQUIRED)),
            errorsOf { required("name", "   ", TextRules.NAME_MAX) },
        )
    }

    @Test
    fun `limits are inclusive`() {
        assertEquals(120, TextRules.validate { required("name", "a".repeat(120), TextRules.NAME_MAX) }.length)
        assertEquals(
            listOf(FieldError("name", FieldErrorCode.TOO_LONG)),
            errorsOf { required("name", "a".repeat(121), TextRules.NAME_MAX) },
        )
    }

    @Test
    fun `the limits of the spec`() {
        assertEquals(120, TextRules.NAME_MAX)
        assertEquals(60, TextRules.DISAMBIGUATOR_MAX)
        assertEquals(40, TextRules.TAG_MAX)
        assertEquals(500, TextRules.CAMPAIGN_DESCRIPTION_MAX)
        assertEquals(10_000, TextRules.LONG_TEXT_MAX)
    }

    @Test
    fun `an optional text may be absent or blank and counts its trimmed length`() {
        assertNull(TextRules.validate { optional("description", null, 5) })
        assertNull(TextRules.validate { optional("description", "   ", 5) })
        assertEquals("abcde", TextRules.validate { optional("description", " abcde ", 5) })
        assertEquals(
            listOf(FieldError("description", FieldErrorCode.TOO_LONG)),
            errorsOf { optional("description", "abcdef", 5) },
        )
    }

    @Test
    fun `every invalid field is named`() {
        val errors =
            errorsOf {
                required("name", "", TextRules.NAME_MAX)
                optional("description", "x".repeat(501), TextRules.CAMPAIGN_DESCRIPTION_MAX)
            }
        assertEquals(listOf("name", "description"), errors.map { it.field })
        assertEquals(listOf("required", "too-long"), errors.map { it.code.code })
    }

    @Test
    fun `tags are trimmed and repeated ones dropped by the same-name rule`() {
        val tags = TextRules.validate { tags("roles", listOf(" Herrero ", "herrero", "Médico", "medico", "Guía"), 40) }
        assertEquals(listOf("Herrero", "Médico", "Guía"), tags)
    }

    @Test
    fun `an empty or too long tag is refused`() {
        assertEquals(
            listOf(FieldError("roles", FieldErrorCode.REQUIRED), FieldError("roles", FieldErrorCode.TOO_LONG)),
            errorsOf { tags("roles", listOf(" ", "a".repeat(41)), TextRules.TAG_MAX) },
        )
    }
}
