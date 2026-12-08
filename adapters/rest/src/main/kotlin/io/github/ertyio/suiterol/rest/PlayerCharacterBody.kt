// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.playercharacters.application.DuplicatePcName
import io.github.ertyio.suiterol.features.playercharacters.application.PcChanges
import io.github.ertyio.suiterol.features.playercharacters.application.PcNotFound
import io.github.ertyio.suiterol.features.playercharacters.domain.PcRef
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.request.receive
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.features.playercharacters.application.PortraitImageNotFound as PcPortraitImageNotFound

/** A player character as it appears in the list of PCs. */
@Serializable
data class PlayerCharacterRefDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    val player: String? = null,
    /** Inactive PCs stay listed; the web shows them in their own group. */
    val active: Boolean,
    /** The image of the portrait; absent when there is none (spec 012). */
    val portraitImageId: String? = null,
)

/** A player character with its whole sheet. */
@Serializable
data class PlayerCharacterDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    val player: String? = null,
    val description: String? = null,
    val bonds: String? = null,
    /** Free role tags, trimmed and without repeats; the classes and trades are links, not roles. */
    val roles: List<String>,
    val active: Boolean,
    /** The image of the portrait; absent when there is none (spec 012). */
    val portraitImageId: String? = null,
)

/** Body of `POST /api/campaigns/{campaignId}/player-characters`. */
@Serializable
data class CreatePlayerCharacterRequest(
    /** Required, at most 120 characters. */
    val name: String = "",
    /** Optional, 1 to 60 characters; tells apart PCs with the same name. */
    val disambiguator: String? = null,
    /** Optional, at most 120 characters. */
    val player: String? = null,
    /** Optional, at most 10,000 characters. */
    val description: String? = null,
    /** Optional free text of bonds, at most 10,000 characters. */
    val bonds: String? = null,
    /** Optional role tags of at most 40 characters each. */
    val roles: List<String>? = null,
)

internal fun PcRef.toDto() =
    PlayerCharacterRefDto(id.toString(), name, disambiguator, player, active, portraitImageId?.toString())

internal fun PlayerCharacter.toDto(): PlayerCharacterDto =
    PlayerCharacterDto(
        id.toString(),
        name,
        disambiguator,
        player,
        description,
        bonds,
        roles,
        active,
        portraitImageId?.toString(),
    )

/** Reads a JSON request body; anything that is not valid for [T] throws [MalformedBody]. */
internal suspend inline fun <reified T : Any> ApplicationCall.receiveEntityBody(): T =
    try {
        receive<T>()
    } catch (_: Exception) {
        throw MalformedBody()
    }

/** The `{pcId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.pcIdOrNotFound(): Uuid =
    parameters["pcId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("pcId")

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

/** Reads the PATCH body of a PC: an absent member is unchanged, `null` clears it (`active` cannot be cleared). */
internal fun JsonObject.toPcChanges(): PcChanges =
    PcChanges(
        name = if ("name" in this) Change.Set(optionalText("name").orEmpty()) else Change.Keep,
        disambiguator = if ("disambiguator" in this) Change.Set(optionalText("disambiguator")) else Change.Keep,
        player = if ("player" in this) Change.Set(optionalText("player")) else Change.Keep,
        description = if ("description" in this) Change.Set(optionalText("description")) else Change.Keep,
        bonds = if ("bonds" in this) Change.Set(optionalText("bonds")) else Change.Keep,
        roles = if ("roles" in this) Change.Set(optionalTexts("roles")) else Change.Keep,
        active =
            if ("active" in this) {
                (this["active"] as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull ?: throw MalformedBody()
            } else {
                null
            },
    )

/** Maps the errors of the PCs to problems; called by [installProblemDetails]. */
internal fun StatusPagesConfig.pcProblems() {
    exception<PcNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<PcPortraitImageNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<DuplicatePcName> { call, cause ->
        val matches: JsonElement =
            buildJsonArray {
                cause.matches.forEach {
                    add(
                        buildJsonObject {
                            put("id", JsonPrimitive(it.id.toString()))
                            put("name", JsonPrimitive(it.name))
                            it.disambiguator?.let { text -> put("disambiguator", JsonPrimitive(text)) }
                        },
                    )
                }
            }
        call.respondProblem(ProblemSlug.DUPLICATE_NAME, HttpStatusCode.Conflict, extra = mapOf("matches" to matches))
    }
}
