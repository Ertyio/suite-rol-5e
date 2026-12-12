// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.domain

/** The longest unit of a "Tiene" or "Está en" link (spec 016 FR-009). */
const val UNIT_MAX = 20

/**
 * The quantity of a "Tiene" or "Está en" link (spec 016 FR-009): positive, up to 12 digits before the point and 6
 * after it. It is text, never a number: [text] is kept as given, so "2.50" stays "2.50" and no digit is lost.
 */
@JvmInline
value class Quantity private constructor(
    val text: String,
) {
    /** Why a text is not a quantity. */
    enum class Problem {
        /** Not a number, zero or negative. */
        NOT_A_QUANTITY,

        /** More than 12 digits before the point or 6 after it. */
        TOO_MANY_DIGITS,
    }

    companion object {
        private const val INTEGER_DIGITS = 12
        private const val DECIMAL_DIGITS = 6
        private val shape = Regex("^[0-9]+(\\.[0-9]+)?$")

        /** The quantity [text] (with a point), or null with the reason in [problem] when it is not one. */
        fun check(text: String): Problem? {
            if (!shape.matches(text)) return Problem.NOT_A_QUANTITY
            val integer = text.substringBefore('.')
            val decimals = text.substringAfter('.', "")
            return when {
                (integer + decimals).all { it == '0' } -> Problem.NOT_A_QUANTITY
                integer.length > INTEGER_DIGITS || decimals.length > DECIMAL_DIGITS -> Problem.TOO_MANY_DIGITS
                else -> null
            }
        }

        /** The quantity [text]; throws [IllegalArgumentException] when [check] finds a problem. */
        fun parse(text: String): Quantity {
            val problem = check(text)
            require(problem == null) { "not a quantity ($problem): $text" }
            return Quantity(text)
        }
    }
}
