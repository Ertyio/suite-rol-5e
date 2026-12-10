// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.concepts.application.DuplicateWorldConceptName
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptChanges
import io.github.ertyio.suiterol.features.concepts.application.WorldConceptNotFound
import io.github.ertyio.suiterol.features.concepts.domain.WorldConcept
import io.github.ertyio.suiterol.features.concepts.domain.WorldConceptRef
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlin.uuid.Uuid

/** A concept as it appears in the list of concepts. */
@Serializable
data class WorldConceptListItemDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** The types, in the order of the sheet. */
    val types: List<String>,
)

/** A concept with its whole sheet. */
@Serializable
data class WorldConceptDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    /** Type tags, trimmed and without repeats. */
    val types: List<String>,
    /** The secret part, apart from the description. */
    val secret: String? = null,
    /** When the concept was created. */
    val createdAt: String,
    /** When it was last changed. */
    val updatedAt: String,
)

/** Body of `POST /api/campaigns/{campaignId}/concepts`. */
@Serializable
data class CreateWorldConceptRequest(
    /** Required, at most 120 characters. */
    val name: String = "",
    /** Optional, 1 to 60 characters; tells apart concepts with the same name. */
    val disambiguator: String? = null,
    /** Optional, at most 10,000 characters. */
    val description: String? = null,
    /** Optional type tags of at most 40 characters each. */
    val types: List<String>? = null,
    /** Optional secret part, at most 10,000 characters. */
    val secret: String? = null,
)

internal fun WorldConceptRef.toDto() = WorldConceptListItemDto(id.toString(), name, disambiguator, types)

internal fun WorldConcept.toDto() =
    WorldConceptDto(
        id.toString(),
        name,
        disambiguator,
        description,
        types,
        secret,
        createdAt.toString(),
        updatedAt.toString(),
    )

/** The `{conceptId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.conceptIdOrNotFound(): Uuid =
    parameters["conceptId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("conceptId")

private fun JsonObject.optionalText(key: String): String? =
    when (val value = this[key]) {
        null, JsonNull -> null
        is JsonPrimitive -> if (value.isString) value.content else throw MalformedBody()
        else -> throw MalformedBody()
    }

private fun JsonObject.optionalTexts(key: String): List<String> =
    when (val value = this[key]) {
        null, JsonNull -> emptyList()
        is JsonArray -> value.map { if (it is JsonPrimitive && it.isString) it.content else throw MalformedBody() }
        else -> throw MalformedBody()
    }

/** Reads the PATCH body of a concept: an absent member is unchanged, `null` clears it. */
internal fun JsonObject.toWorldConceptChanges(): WorldConceptChanges =
    WorldConceptChanges(
        name = if ("name" in this) Change.Set(optionalText("name").orEmpty()) else Change.Keep,
        disambiguator = if ("disambiguator" in this) Change.Set(optionalText("disambiguator")) else Change.Keep,
        description = if ("description" in this) Change.Set(optionalText("description")) else Change.Keep,
        types = if ("types" in this) Change.Set(optionalTexts("types")) else Change.Keep,
        secret = if ("secret" in this) Change.Set(optionalText("secret")) else Change.Keep,
    )

/** Maps the errors of the concepts to problems; called by [installProblemDetails]. */
internal fun StatusPagesConfig.conceptProblems() {
    exception<WorldConceptNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<DuplicateWorldConceptName> { call, cause ->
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

/** What deleting a concept takes with it, as the deletion dialog reads it (spec 014 FR-008). */
@Serializable
data class WorldConceptImpactDto(
    val name: String,
    /** Texts of other entities that mention it; they keep its last name as plain text. */
    val mentions: Int,
    /** Free relations of the concept, in either direction. */
    val freeRelations: Int,
    /** Information items about it; they stay when it is deleted. */
    val informationItems: Int,
    /** PCs that keep a copy of its common knowledge block, which survives the deletion. */
    val copiesKept: Int,
)
