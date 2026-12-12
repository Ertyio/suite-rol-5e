// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassChanges
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassNotFound
import io.github.ertyio.suiterol.features.characterclasses.application.DuplicateCharacterClassName
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClassRef
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlin.uuid.Uuid

/** A class or trade as it appears in lists. */
@Serializable
data class CharacterClassRefDto(
    val id: String,
    val name: String,
)

/** A class or trade: a name, unique in the campaign, and an optional description. */
@Serializable
data class CharacterClassDto(
    val id: String,
    val name: String,
    /** Optional description (at most 10,000 characters, with mentions); absent when the class has none. */
    val description: String? = null,
    /** ISO-8601 instant. */
    val createdAt: String,
    /** ISO-8601 instant. */
    val updatedAt: String,
)

/** A PC or an NPC that has a class or trade. */
@Serializable
data class ClassHolderDto(
    val id: String,
    /** `PC` or `NPC`. */
    val type: EntityType,
    val name: String,
    val disambiguator: String? = null,
    /** The image of the portrait of an NPC or a PC; absent when there is none or the entity is of another type. */
    val portraitImageId: String? = null,
)

/** Body of `POST /api/campaigns/{campaignId}/character-classes`. */
@Serializable
data class CreateCharacterClassRequest(
    /** Required, at most 120 characters, unique ignoring case and accents. */
    val name: String = "",
)

internal fun EntitySummary.toHolderDto() =
    ClassHolderDto(ref.id.toString(), ref.type, name, disambiguator, portraitImageId?.toString())

internal fun EntitySummary.toClassRefDto() = CharacterClassRefDto(ref.id.toString(), name)

internal fun CharacterClassRef.toDto() = CharacterClassRefDto(id.toString(), name)

internal fun CharacterClass.toDto() =
    CharacterClassDto(id.toString(), name, description, createdAt.toString(), updatedAt.toString())

/** The `{classId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.classIdOrNotFound(): Uuid =
    parameters["classId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("classId")

private fun JsonObject.optionalText(key: String): String? =
    when (val value = this[key]) {
        null, JsonNull -> null
        is JsonPrimitive -> if (value.isString) value.content else throw MalformedBody()
        else -> throw MalformedBody()
    }

/** Reads the PATCH body of a class: an absent member is unchanged, `null` clears the description (spec 014 FR-015). */
internal fun JsonObject.toCharacterClassChanges(): CharacterClassChanges =
    CharacterClassChanges(
        name = if ("name" in this) Change.Set(optionalText("name").orEmpty()) else Change.Keep,
        description = if ("description" in this) Change.Set(optionalText("description")) else Change.Keep,
    )

/** Maps the errors of the classes to problems; called by [installProblemDetails]. */
internal fun StatusPagesConfig.characterClassProblems() {
    specializationProblems()
    exception<CharacterClassNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<DuplicateCharacterClassName> { call, cause ->
        val matches: JsonElement =
            buildJsonArray {
                cause.matches.forEach {
                    add(
                        buildJsonObject {
                            put("id", JsonPrimitive(it.id.toString()))
                            put("name", JsonPrimitive(it.name))
                        },
                    )
                }
            }
        call.respondProblem(ProblemSlug.DUPLICATE_NAME, HttpStatusCode.Conflict, extra = mapOf("matches" to matches))
    }
}
