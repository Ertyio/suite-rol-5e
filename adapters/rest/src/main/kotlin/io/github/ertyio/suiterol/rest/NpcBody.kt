// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.npcs.domain.DimensionFilter
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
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

private inline fun <reified E : Enum<E>> JsonObject.optionalEnum(key: String): E? =
    optionalText(key)?.let { text -> enumValues<E>().firstOrNull { it.name == text } ?: throw MalformedBody() }

/** A list filter query value: absent is no filter, `NONE` is "Sin indicar", otherwise a value of the dimension. */
internal inline fun <reified E : Enum<E>> dimensionFilter(value: String?): DimensionFilter<E> =
    when (value) {
        null -> DimensionFilter.any()
        "NONE" -> DimensionFilter.unset()
        else -> DimensionFilter.only(enumValues<E>().firstOrNull { it.name == value } ?: throw MalformedBody())
    }

internal fun JsonObject.toNpcChanges(): NpcChanges =
    NpcChanges(
        name = if ("name" in this) Change.Set(optionalText("name").orEmpty()) else Change.Keep,
        disambiguator = if ("disambiguator" in this) Change.Set(optionalText("disambiguator")) else Change.Keep,
        description = if ("description" in this) Change.Set(optionalText("description")) else Change.Keep,
        motivations = if ("motivations" in this) Change.Set(optionalText("motivations")) else Change.Keep,
        roles = if ("roles" in this) Change.Set(optionalTexts("roles")) else Change.Keep,
        partyStance = if ("partyStance" in this) Change.Set(optionalEnum<PartyStance>("partyStance")) else Change.Keep,
        narrativeStatus =
            if ("narrativeStatus" in this) {
                Change.Set(optionalEnum<NarrativeStatus>("narrativeStatus"))
            } else {
                Change.Keep
            },
        secret = if ("secret" in this) Change.Set(optionalText("secret")) else Change.Keep,
    )
