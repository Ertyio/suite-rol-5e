// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.locations.application.LocationChanges
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.uuid.Uuid

// Reading of the PATCH body of a location: an absent member is unchanged, `null` clears it.

internal fun String.toUuidOrMalformed(): Uuid = runCatching { Uuid.parse(this) }.getOrElse { throw MalformedBody() }

private fun JsonObject.optionalText(key: String): String? =
    when (val value = this[key]) {
        null, JsonNull -> null
        is JsonPrimitive -> if (value.isString) value.content else throw MalformedBody()
        else -> throw MalformedBody()
    }

private fun JsonObject.optionalTexts(key: String): List<String> =
    when (val value = this[key]) {
        null, JsonNull -> {
            emptyList()
        }

        is JsonArray -> {
            value.map {
                if (it is JsonPrimitive && it.isString) it.content else throw MalformedBody()
            }
        }

        else -> {
            throw MalformedBody()
        }
    }

internal fun JsonObject.toChanges(): LocationChanges =
    LocationChanges(
        name = if ("name" in this) Change.Set(optionalText("name").orEmpty()) else Change.Keep,
        disambiguator = if ("disambiguator" in this) Change.Set(optionalText("disambiguator")) else Change.Keep,
        description = if ("description" in this) Change.Set(optionalText("description")) else Change.Keep,
        secret = if ("secret" in this) Change.Set(optionalText("secret")) else Change.Keep,
        types = if ("types" in this) Change.Set(optionalTexts("types")) else Change.Keep,
        parentId =
            if ("parentId" in this) {
                Change.Set(optionalText("parentId")?.toUuidOrMalformed())
            } else {
                Change.Keep
            },
    )
