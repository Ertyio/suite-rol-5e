// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

/** Why a field was rejected. */
enum class FieldErrorCode(
    /** Stable code used in the `validation-failed` problem. */
    val code: String,
) {
    /** The field is empty and it is required. */
    REQUIRED("required"),

    /** The field exceeds its length limit. */
    TOO_LONG("too-long"),
}

/** One invalid [field] and the reason [code]. */
data class FieldError(
    val field: String,
    val code: FieldErrorCode,
)

/** Thrown when one or more fields are invalid; nothing has been saved. */
class InvalidFields(
    val errors: List<FieldError>,
) : RuntimeException("Invalid fields: " + errors.joinToString { "${it.field} (${it.code.code})" })
