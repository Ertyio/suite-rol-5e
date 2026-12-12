// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.features.links.domain.Quantity
import io.github.ertyio.suiterol.features.links.domain.UNIT_MAX

/** The quantity and the unit of a "Tiene" or "Está en" link, validated (spec 016 FR-009); either may be absent. */
data class HoldingAmount(
    val quantity: String?,
    val unit: String?,
) {
    companion object {
        /**
         * [quantity] is trimmed and a blank one is absent; anything else must be a [Quantity]: not a number, zero or
         * negative is `required` and too many digits `too-long`, on the field `quantity`. [unit] is trimmed, blank is
         * absent and over 20 characters is `too-long` on `unit`. Throws [InvalidFields] naming every bad field.
         */
        fun of(
            quantity: String?,
            unit: String?,
        ): HoldingAmount {
            val cleanQuantity = quantity?.trim()?.takeIf { it.isNotEmpty() }
            val cleanUnit = unit?.trim()?.takeIf { it.isNotEmpty() }
            val errors = mutableListOf<FieldError>()
            cleanQuantity?.let { text ->
                when (Quantity.check(text)) {
                    null -> Unit
                    Quantity.Problem.NOT_A_QUANTITY -> errors += FieldError("quantity", FieldErrorCode.REQUIRED)
                    Quantity.Problem.TOO_MANY_DIGITS -> errors += FieldError("quantity", FieldErrorCode.TOO_LONG)
                }
            }
            if (cleanUnit != null && cleanUnit.length > UNIT_MAX) errors += FieldError("unit", FieldErrorCode.TOO_LONG)
            if (errors.isNotEmpty()) throw InvalidFields(errors)
            return HoldingAmount(cleanQuantity, cleanUnit)
        }
    }
}
