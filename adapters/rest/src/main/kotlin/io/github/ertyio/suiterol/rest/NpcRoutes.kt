// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.npcs.application.DuplicateNpcName
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcNotFound
import io.github.ertyio.suiterol.features.npcs.application.PortraitImageNotFound
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.NpcRef
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlin.uuid.Uuid

/** An NPC as it appears in the list of NPCs. */
@Serializable
data class NpcRefDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** `UNKNOWN`, `ALLY`, `COMPANION`, `FORMER_COMPANION` or `ENEMY`; absent when not set. */
    val partyStance: String? = null,
    /** `ALIVE`, `WOUNDED`, `MISSING` or `DEAD`; absent when not set. */
    val narrativeStatus: String? = null,
    /** The image of the portrait; absent when there is none (spec 012). */
    val portraitImageId: String? = null,
)

/** An NPC with its whole sheet. */
@Serializable
data class NpcDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    val motivations: String? = null,
    /** Role tags, trimmed and without repeats. */
    val roles: List<String>,
    /** `UNKNOWN`, `ALLY`, `COMPANION`, `FORMER_COMPANION` or `ENEMY`; absent when not set. */
    val partyStance: String? = null,
    /** `ALIVE`, `WOUNDED`, `MISSING` or `DEAD`; absent when not set. */
    val narrativeStatus: String? = null,
    /** The secret part, stored apart from the description; at most 10,000 characters. */
    val secret: String? = null,
    /** The image of the portrait; absent when there is none (spec 012). */
    val portraitImageId: String? = null,
)

/** Body of `POST /api/campaigns/{campaignId}/npcs`. */
@Serializable
data class CreateNpcRequest(
    /** Required, at most 120 characters. */
    val name: String = "",
    /** Optional, 1 to 60 characters; tells apart NPCs with the same name. */
    val disambiguator: String? = null,
    /** Optional, at most 10,000 characters. */
    val description: String? = null,
    /** Optional, at most 10,000 characters. */
    val motivations: String? = null,
    /** Optional role tags of at most 40 characters each. */
    val roles: List<String>? = null,
)

internal fun NpcRef.toDto() =
    NpcRefDto(id.toString(), name, disambiguator, partyStance?.name, narrativeStatus?.name, portraitImageId?.toString())

internal fun Npc.toDto() =
    NpcDto(
        id.toString(),
        name,
        disambiguator,
        description,
        motivations,
        roles,
        partyStance?.name,
        narrativeStatus?.name,
        secret,
        portraitImageId?.toString(),
    )

internal suspend inline fun <reified T : Any> ApplicationCall.receiveNpcBody(): T =
    try {
        receive<T>()
    } catch (_: Exception) {
        throw MalformedBody()
    }

/** The `{npcId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.npcIdOrNotFound(): Uuid =
    parameters["npcId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("npcId")

/** Maps the errors of the NPCs to problems (FR-009, FR-013); called by [installProblemDetails]. */
internal fun StatusPagesConfig.npcProblems() {
    exception<NpcNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<PortraitImageNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<DuplicateNpcName> { call, cause ->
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

/** Routes of the NPCs of a campaign (FR-010 to FR-014). Business errors are mapped by [installProblemDetails]. */
fun Route.npcRoutes(gateway: CampaignGateway) {
    /*
     * The NPCs of the campaign, ordered alphabetically ignoring case and accents, optionally filtered by party
     * stance, narrative status and role (all must match).
     *
     * Tag: NPCs
     *
     * Parameters:
     *  - partyStance [query] A party stance, or `NONE` for NPCs without one; absent lists every NPC.
     *  - narrativeStatus [query] A narrative status, or `NONE` for NPCs without one; absent lists every NPC.
     *  - value [query] A role to keep (a text role or the name of a class or trade, not those it specializes);
     *    repeat it for several: the NPCs that have any of them, ignoring case and accents, and that also pass the
     *    other filters. Absent keeps every one.
     *
     * Responses:
     *  - 200 application/json The NPCs as id, name, disambiguator, party stance and narrative status.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a filter value is not valid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/npcs") {
        val id = call.campaignIdOrNotFound()
        val stance = dimensionFilter<PartyStance>(call.request.queryParameters["partyStance"])
        val status = dimensionFilter<NarrativeStatus>(call.request.queryParameters["narrativeStatus"])
        val values = call.valueParameters()
        call.respond(
            gateway.inCampaign(id) {
                it.npcs
                    .list(stance, status)
                    .classifiedBy(it.listFilters.npcs, values) { npc -> npc.id }
                    .map { npc -> npc.toDto() }
            },
        )
    }

    /*
     * Create an NPC; only the name is required. A name equal (ignoring case, accents and extra spaces) to another
     * NPC's is refused unless a disambiguator that is not yet used with that name is given.
     *
     * Tag: NPCs
     *
     * Responses:
     *  - 201 application/json [NpcDto] The created NPC.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/npcs") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveNpcBody<CreateNpcRequest>()
        val new = NewNpc(body.name, body.disambiguator, body.description, body.motivations, body.roles.orEmpty())
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.npcs.create(new) }.toDto())
    }

    /*
     * Get an NPC with its whole sheet.
     *
     * Tag: NPCs
     *
     * Responses:
     *  - 200 application/json [NpcDto] The NPC.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    get("/api/campaigns/{campaignId}/npcs/{npcId}") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.npcs.get(npcId) }.toDto())
    }

    /*
     * Change an NPC. The body is a JSON object with optional `name`, `disambiguator`, `description`,
     * `motivations`, `roles`, `partyStance`, `narrativeStatus` and `secret`: an absent member is unchanged and
     * `null` clears it.
     *
     * Tag: NPCs
     *
     * Responses:
     *  - 200 application/json [NpcDto] The updated NPC.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    patch("/api/campaigns/{campaignId}/npcs/{npcId}") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        val changes = call.receiveNpcBody<JsonObject>().toNpcChanges()
        call.respond(gateway.inCampaign(id) { it.npcs.update(npcId, changes) }.toDto())
    }

    /*
     * Roles already used in the campaign that start with `prefix` (ignoring case and accents), sorted,
     * at most 20.
     *
     * Tag: NPCs
     *
     * Parameters:
     *  - prefix [query] The typed text; empty or absent suggests the first roles.
     *
     * Responses:
     *  - 200 application/json The roles.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/npc-roles") {
        val id = call.campaignIdOrNotFound()
        val prefix = call.request.queryParameters["prefix"].orEmpty()
        call.respond(gateway.inCampaign(id) { it.npcs.roleSuggestions(prefix) })
    }

    /*
     * Set or replace the portrait of an NPC with an image of the campaign. It changes neither the NPC's last change
     * nor its search document.
     *
     * Tag: NPCs
     *
     * Responses:
     *  - 204 The image is the NPC's portrait.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the body has no valid `imageId`.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, NPC or image of the campaign.
     */
    put("/api/campaigns/{campaignId}/npcs/{npcId}/portrait") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        val body = call.receiveNpcBody<PortraitRequest>()
        val imageId = body.imageId?.asBodyId() ?: throw MalformedBody()
        gateway.inCampaign(id) { it.npcs.setPortrait(npcId, imageId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Remove the portrait of an NPC; the image stays in the campaign. Removing one the NPC does not have changes
     * nothing.
     *
     * Tag: NPCs
     *
     * Responses:
     *  - 204 The NPC has no portrait.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    delete("/api/campaigns/{campaignId}/npcs/{npcId}/portrait") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        gateway.inCampaign(id) { it.npcs.removePortrait(npcId) }
        call.respond(HttpStatusCode.NoContent)
    }
}
