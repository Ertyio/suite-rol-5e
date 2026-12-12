// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.features.links.application.HoldingAmount
import io.github.ertyio.suiterol.features.links.domain.Quantity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Spec 016 FR-009: every case of the quantity and the unit. */
class QuantityTest {
    @Test
    fun `a positive decimal is kept exactly as written, digit by digit`() {
        listOf("3", "2.5", "2.50", "0.000001", "123456789012.5", "123456789012.123456", "007", "0.5").forEach {
            assertEquals(it, Quantity.parse(it).text)
            assertNull(Quantity.check(it), it)
        }
    }

    @Test
    fun `zero, negative, not a number and other separators are not a quantity`() {
        listOf("0", "0.0", "0.000000", "-1", "-0.5", "dos", "", " ", "2,5", "1e3", ".5", "5.", "1.2.3", "+1", "1 000")
            .forEach { assertEquals(Quantity.Problem.NOT_A_QUANTITY, Quantity.check(it), "'$it'") }
    }

    @Test
    fun `more than 12 digits before the point or 6 after are too many`() {
        listOf("1234567890123", "0.1234567", "1234567890123.5").forEach {
            assertEquals(Quantity.Problem.TOO_MANY_DIGITS, Quantity.check(it), it)
        }
        assertFailsWith<IllegalArgumentException> { Quantity.parse("0") }
    }

    @Test
    fun `a blank quantity or unit is absent and the unit is trimmed`() {
        assertEquals(HoldingAmount(null, null), HoldingAmount.of(null, null))
        assertEquals(HoldingAmount(null, null), HoldingAmount.of("  ", "  "))
        assertEquals(HoldingAmount("2.50", "kg"), HoldingAmount.of(" 2.50 ", " kg "))
        assertEquals(HoldingAmount(null, "un saco"), HoldingAmount.of(null, "un saco"))
        assertEquals(HoldingAmount("3", null), HoldingAmount.of("3", null))
    }

    @Test
    fun `a unit of 20 characters is allowed and one of 21 is too long`() {
        assertEquals("u".repeat(20), HoldingAmount.of(null, "u".repeat(20)).unit)
        val error = assertFailsWith<InvalidFields> { HoldingAmount.of(null, "u".repeat(21)) }
        assertEquals(listOf(FieldError("unit", FieldErrorCode.TOO_LONG)), error.errors)
    }

    @Test
    fun `a bad quantity and a bad unit are both named`() {
        val error = assertFailsWith<InvalidFields> { HoldingAmount.of("0", "u".repeat(21)) }
        assertEquals(
            listOf(FieldError("quantity", FieldErrorCode.REQUIRED), FieldError("unit", FieldErrorCode.TOO_LONG)),
            error.errors,
        )
        val digits = assertFailsWith<InvalidFields> { HoldingAmount.of("1234567890123", null) }
        assertEquals(listOf(FieldError("quantity", FieldErrorCode.TOO_LONG)), digits.errors)
    }
}
