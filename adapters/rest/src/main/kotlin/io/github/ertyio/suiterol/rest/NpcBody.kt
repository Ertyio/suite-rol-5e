// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Reading of the PATCH body of an NPC: an absent member is unchanged, `null` clears it.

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

internal fun JsonObject.toNpcChanges(): NpcChanges =
    NpcChanges(
        name = if ("name" in this) Change.Set(optionalText("name").orEmpty()) else Change.Keep,
        disambiguator = if ("disambiguator" in this) Change.Set(optionalText("disambiguator")) else Change.Keep,
        description = if ("description" in this) Change.Set(optionalText("description")) else Change.Keep,
        motivations = if ("motivations" in this) Change.Set(optionalText("motivations")) else Change.Keep,
        roles = if ("roles" in this) Change.Set(optionalTexts("roles")) else Change.Keep,
    )
