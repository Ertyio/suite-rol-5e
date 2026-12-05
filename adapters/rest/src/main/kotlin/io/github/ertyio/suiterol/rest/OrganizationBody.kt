// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.organizations.application.DuplicateOrganizationName
import io.github.ertyio.suiterol.features.organizations.application.OrganizationChanges
import io.github.ertyio.suiterol.features.organizations.application.OrganizationNotFound
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import io.github.ertyio.suiterol.features.organizations.domain.OrganizationRef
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

/** An organization as it appears in the list of organizations. */
@Serializable
data class OrganizationRefDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
)

/** An organization with its whole sheet. */
@Serializable
data class OrganizationDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    /** Type tags, trimmed and without repeats. */
    val types: List<String>,
    /** The secret part, apart from the description. */
    val secret: String? = null,
)

/** Body of `POST /api/campaigns/{campaignId}/organizations`. */
@Serializable
data class CreateOrganizationRequest(
    /** Required, at most 120 characters. */
    val name: String = "",
    /** Optional, 1 to 60 characters; tells apart organizations with the same name. */
    val disambiguator: String? = null,
    /** Optional, at most 10,000 characters. */
    val description: String? = null,
    /** Optional type tags of at most 40 characters each. */
    val types: List<String>? = null,
    /** Optional secret part, at most 10,000 characters. */
    val secret: String? = null,
)

internal fun OrganizationRef.toDto() = OrganizationRefDto(id.toString(), name, disambiguator)

internal fun Organization.toDto() = OrganizationDto(id.toString(), name, disambiguator, description, types, secret)

/** The `{organizationId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.organizationIdOrNotFound(): Uuid =
    parameters["organizationId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("organizationId")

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

/** Reads the PATCH body of an organization: an absent member is unchanged, `null` clears it. */
internal fun JsonObject.toOrganizationChanges(): OrganizationChanges =
    OrganizationChanges(
        name = if ("name" in this) Change.Set(optionalText("name").orEmpty()) else Change.Keep,
        disambiguator = if ("disambiguator" in this) Change.Set(optionalText("disambiguator")) else Change.Keep,
        description = if ("description" in this) Change.Set(optionalText("description")) else Change.Keep,
        types = if ("types" in this) Change.Set(optionalTexts("types")) else Change.Keep,
        secret = if ("secret" in this) Change.Set(optionalText("secret")) else Change.Keep,
    )

/** Maps the errors of the organizations to problems; called by [installProblemDetails]. */
internal fun StatusPagesConfig.organizationProblems() {
    exception<OrganizationNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<DuplicateOrganizationName> { call, cause ->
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
