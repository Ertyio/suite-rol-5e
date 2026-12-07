// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.links.application.FreeRelationPatch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

private fun JsonObject.text(key: String): String? =
    when (val value = this[key]) {
        null -> null
        JsonNull -> ""
        is JsonPrimitive -> if (value.isString) value.content else throw MalformedBody()
        else -> throw MalformedBody()
    }

private fun JsonObject.line(key: String): String? = text(key)?.oneLineOrMalformed()

private fun JsonObject.flag(key: String): Boolean? =
    when (val value = this[key]) {
        null -> null
        is JsonPrimitive -> if (value.isString) throw MalformedBody() else value.booleanOrNull ?: throw MalformedBody()
        else -> throw MalformedBody()
    }

private fun JsonObject.texts(key: String): List<String>? =
    when (val value = this[key]) {
        null -> {
            null
        }

        JsonNull -> {
            emptyList()
        }

        is JsonArray -> {
            value.map {
                if (it is JsonPrimitive &&
                    it.isString
                ) {
                    it.content.oneLineOrMalformed()
                } else {
                    throw MalformedBody()
                }
            }
        }

        else -> {
            throw MalformedBody()
        }
    }

/**
 * Reads the PATCH body: an absent member is unchanged; `inverseLabel` and `description` empty or `null` remove it;
 * `invert: true` reads the relation from the other end.
 */
internal fun JsonObject.toFreeRelationPatch() =
    FreeRelationPatch(
        label = line("label"),
        inverseLabel = line("inverseLabel"),
        categories = texts("categories"),
        validity = text("validity")?.toValidity(),
        draft = flag("draft"),
        description = text("description"),
        highlighted = flag("highlighted"),
        invert = flag("invert") ?: false,
    )
