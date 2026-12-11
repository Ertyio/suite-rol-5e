// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.CampaignDetails
import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.Campaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.uuid.Uuid

/** A campaign as the API returns it; instants are ISO-8601. */
@Serializable
data class CampaignDto(
    /** UUIDv7 of the campaign. */
    val id: String,
    val name: String,
    val description: String? = null,
    /** When the campaign was created. */
    val createdAt: String,
    /** When it was last opened; equal to `createdAt` while it was never opened. */
    val lastUsedAt: String,
)

/** What a campaign contains. */
@Serializable
data class CampaignContentsDto(
    val pcs: Int,
    val npcs: Int,
    val locations: Int,
    val organizations: Int,
    val information: Int,
    val characterClasses: Int,
    val worldConcepts: Int,
)

/** A campaign with the number of entities it contains. */
@Serializable
data class CampaignDetailsDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val createdAt: String,
    val lastUsedAt: String,
    val contents: CampaignContentsDto,
)

/** Body of `POST /api/campaigns`. */
@Serializable
data class CreateCampaignRequest(
    /** Required, at most 120 characters, unique among campaigns ignoring case, accents and extra spaces. */
    val name: String = "",
    /** Optional, at most 500 characters. */
    val description: String? = null,
)

/** One rejected field of a `validation-failed` problem. */
@Serializable
data class FieldProblem(
    val field: String,
    /** `required` or `too-long`. */
    val code: String,
)

/** Problem `validation-failed` (400). */
@Serializable
data class ValidationProblem(
    val type: String,
    val title: String,
    val status: Int,
    val errors: List<FieldProblem>,
)

internal fun Campaign.toDto(): CampaignDto {
    val created = createdAt.toString()
    return CampaignDto(id.toString(), name, description, created, lastUsedAt.toString())
}

private fun CampaignDetails.toDto() =
    CampaignDetailsDto(
        campaign.id.toString(),
        campaign.name,
        campaign.description,
        campaign.createdAt.toString(),
        campaign.lastUsedAt.toString(),
        CampaignContentsDto(
            contents[EntityType.PC] ?: 0,
            contents[EntityType.NPC] ?: 0,
            contents[EntityType.LOCATION] ?: 0,
            contents[EntityType.ORGANIZATION] ?: 0,
            contents[EntityType.INFORMATION] ?: 0,
            contents[EntityType.CHARACTER_CLASS] ?: 0,
            contents[EntityType.WORLD_CONCEPT] ?: 0,
        ),
    )

private fun String?.toCampaignId(): CampaignId? = this?.let { runCatching { CampaignId(Uuid.parse(it)) }.getOrNull() }

private suspend inline fun <reified T : Any> ApplicationCall.receiveBody(): T =
    try {
        receive<T>()
    } catch (_: Exception) {
        throw MalformedBody()
    }

private fun JsonObject.text(key: String): String? =
    when (val value = this[key]) {
        null, JsonNull -> null
        is JsonPrimitive -> if (value.isString) value.content else throw MalformedBody()
        else -> throw MalformedBody()
    }

/**
 * The path parameter as an id; a malformed one throws [MalformedPathId] so [installProblemDetails] answers
 * 404 `not-found` exactly as for an unknown campaign (responding here would be replaced by the status handler).
 */
internal fun ApplicationCall.campaignIdOrNotFound(): CampaignId {
    val id = parameters["campaignId"].toCampaignId()
    return id ?: throw MalformedPathId("campaignId")
}

/** Routes of `/api/campaigns` (FR-001 to FR-008). Business errors are mapped by [installProblemDetails]. */
fun Route.campaignRoutes(gateway: CampaignGateway) {
    /*
     * List the campaigns, most recently used first.
     *
     * Tag: Campaigns
     *
     * Responses:
     *  - 200 application/json The campaigns.
     */
    get("/api/campaigns") {
        call.respond(gateway.campaigns.list().map { it.toDto() })
    }

    /*
     * Create a campaign and its database.
     *
     * Tag: Campaigns
     *
     * Responses:
     *  - 201 application/json [CampaignDto] The created campaign.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 409 application/problem+json [ProblemDetail] `campaign-name-taken`: another campaign has this name.
     */
    post("/api/campaigns") {
        val body = call.receiveBody<CreateCampaignRequest>()
        val campaign = gateway.campaigns.create(body.name, body.description)
        call.respond(HttpStatusCode.Created, campaign.toDto())
    }

    /*
     * Get a campaign with the number of PCs, NPCs, locations, organizations and information items it contains.
     *
     * Tag: Campaigns
     *
     * Responses:
     *  - 200 application/json [CampaignDetailsDto] The campaign.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}") {
        val id = call.campaignIdOrNotFound()
        call.respond(gateway.campaigns.get(id).toDto())
    }

    /*
     * Rename a campaign or change its description. The body is a JSON object with optional `name`
     * and `description` (an absent member is unchanged, a `null` description clears it).
     *
     * Tag: Campaigns
     *
     * Responses:
     *  - 200 application/json [CampaignDto] The updated campaign.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [ProblemDetail] `campaign-name-taken`: another campaign has this name.
     */
    patch("/api/campaigns/{campaignId}") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveBody<JsonObject>()
        val name: Change<String> = if ("name" in body) Change.Set(body.text("name").orEmpty()) else Change.Keep
        val description: Change<String?> =
            if ("description" in body) Change.Set(body.text("description")) else Change.Keep
        call.respond(gateway.campaigns.update(id, name, description).toDto())
    }

    /*
     * Open a campaign: its database becomes the active one and its last use is recorded.
     *
     * Tag: Campaigns
     *
     * Responses:
     *  - 200 application/json [CampaignDto] The opened campaign.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [ProblemDetail] `campaign-newer-version`: created by a newer version of the app.
     */
    post("/api/campaigns/{campaignId}/open") {
        val id = call.campaignIdOrNotFound()
        call.respond(gateway.campaigns.open(id).toDto())
    }

    /*
     * Delete a campaign and its folder; `confirmName` must equal the campaign name exactly.
     *
     * Tag: Campaigns
     *
     * Parameters:
     *  - confirmName [query] The exact name of the campaign.
     *
     * Responses:
     *  - 204 The campaign was deleted.
     *  - 400 application/problem+json [ProblemDetail] `deletion-not-confirmed`: the confirmation is missing or differs.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}") {
        val id = call.campaignIdOrNotFound()
        gateway.campaigns.delete(id, call.request.queryParameters["confirmName"])
        call.respond(HttpStatusCode.NoContent)
    }
}
