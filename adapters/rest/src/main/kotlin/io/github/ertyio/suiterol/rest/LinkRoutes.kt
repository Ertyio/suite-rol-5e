// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.application.AboutTargetNotFound
import io.github.ertyio.suiterol.features.links.application.EntityNotFound
import io.github.ertyio.suiterol.features.links.application.LinkNotFound
import io.github.ertyio.suiterol.features.links.application.MentionedInEntry
import io.github.ertyio.suiterol.features.links.application.SpecializationNotFound
import io.github.ertyio.suiterol.features.links.domain.FrequentedLocation
import io.github.ertyio.suiterol.features.links.domain.NpcAtLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import kotlinx.serialization.Serializable

/** A location an NPC frequents, with the path that leads to it. */
@Serializable
data class FrequentedLocationDto(
    val location: EntityRefDto,
    /** From the root of the location tree to the location itself, which is the last element. */
    val path: List<EntityRefDto>,
)

/** An NPC that frequents a location. */
@Serializable
data class NpcAtLocationDto(
    val npc: NpcRefDto,
    /** The location the NPC frequents. */
    val location: EntityRefDto,
    /** From just below the location that was asked for down to [location]; empty when it is the same one. */
    val relativePath: List<EntityRefDto>,
)

/** The entity whose text mentions another one. */
@Serializable
data class MentionSourceDto(
    /** `NPC`, `PC`, `LOCATION`, `ORGANIZATION`, `INFORMATION`, `CHARACTER_CLASS` or `WORLD_CONCEPT`. */
    val type: EntityType,
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** Information items only: not yet canon. False for every other type. */
    val draft: Boolean,
    /** Information items only: a belief that may be false. False for every other type. */
    val rumor: Boolean,
    /** The image of the portrait of an NPC or a PC; absent when there is none or the entity is of another type. */
    val portraitImageId: String? = null,
)

/** A long text that mentions an entity. */
@Serializable
data class MentionedInDto(
    val source: MentionSourceDto,
    /** The text of the source: `description`, `secret`, `bonds` or `text`. */
    val field: String,
    /** When the source last changed (ISO 8601), absent when unknown. */
    val updatedAt: String? = null,
)

private fun EntitySummary.toMentionSourceDto() =
    MentionSourceDto(
        ref.type,
        ref.id.toString(),
        name,
        disambiguator,
        draft,
        rumor,
        portraitImageId?.toString(),
    )

private fun MentionedInEntry.toDto() =
    MentionedInDto(source.toMentionSourceDto(), field.stored, source.updatedAt?.toString())

internal fun EntitySummary.toEntityRefDto() =
    EntityRefDto(ref.id.toString(), name, disambiguator, portraitImageId?.toString())

private fun EntitySummary.toNpcRefDto() =
    NpcRefDto(ref.id.toString(), name, disambiguator, portraitImageId = portraitImageId?.toString())

private fun List<EntitySummary>.toLocationRefs() = map { it.toEntityRefDto() }

internal fun FrequentedLocation.toDto() = FrequentedLocationDto(location.toEntityRefDto(), path.toLocationRefs())

private fun NpcAtLocation.toDto(): NpcAtLocationDto {
    val relative = relativePath.toLocationRefs()
    return NpcAtLocationDto(npc.toNpcRefDto(), location.toEntityRefDto(), relative)
}

/** Maps the errors of the links to problems (FR-009); called by [installProblemDetails]. */
internal fun StatusPagesConfig.linkProblems() {
    exception<EntityNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<AboutTargetNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<LinkNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<SpecializationNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
}

/** Routes of the links between NPCs and locations (FR-021 to FR-023). Errors are mapped by [installProblemDetails]. */
fun Route.linkRoutes(gateway: CampaignGateway) {
    /*
     * Say that an NPC frequents a location. Doing it again changes nothing. The link is visible to the game master
     * only.
     *
     * Tag: Links
     *
     * Responses:
     *  - 204 The NPC frequents the location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, NPC or location.
     */
    put("/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        gateway.inCampaign(id) { it.links.addFrequents(npcId, locationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Say that an NPC no longer frequents a location. Removing a link that does not exist changes nothing.
     *
     * Tag: Links
     *
     * Responses:
     *  - 204 The NPC does not frequent the location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        gateway.inCampaign(id) { it.links.removeFrequents(npcId, locationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The locations an NPC frequents, ordered alphabetically, each with its path.
     *
     * Tag: Links
     *
     * Responses:
     *  - 200 application/json The locations, each with its path.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    get("/api/campaigns/{campaignId}/npcs/{npcId}/frequented-locations") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.frequentedLocations(npcId) }.map { it.toDto() })
    }

    /*
     * The NPCs that frequent a location; with `includeContained=true` also those of every location below it, one
     * entry per location the NPC frequents.
     *
     * Tag: Links
     *
     * Parameters:
     *  - includeContained [query] `true` or `false` (the default).
     *
     * Responses:
     *  - 200 application/json The NPCs, each with its location and relative path.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: `includeContained` is not a boolean.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     */
    get("/api/campaigns/{campaignId}/locations/{locationId}/npcs") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val includeContained =
            when (val text = call.request.queryParameters["includeContained"]) {
                null -> false
                else -> text.toBooleanStrictOrNull() ?: throw MalformedBody()
            }
        val found = gateway.inCampaign(id) { it.links.npcsOfLocation(locationId, includeContained) }
        call.respond(found.map { it.toDto() })
    }

    /*
     * Create an NPC from a location's sheet: the NPC and its link to the location are stored together, or neither
     * is. The body is the one of `POST /npcs`.
     *
     * Tag: Links
     *
     * Responses:
     *  - 201 application/json [NpcDto] The created NPC.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/locations/{locationId}/npcs") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        // Received here, not through receiveNpcBody: the OpenAPI plugin does not always see the body type
        // through an inline helper of another file, which made the generated contract unstable.
        val body =
            try {
                call.receive<CreateNpcRequest>()
            } catch (_: Exception) {
                throw MalformedBody()
            }
        val new = NewNpc(body.name, body.disambiguator, body.description, body.motivations, body.roles.orEmpty())
        val npc = gateway.inCampaign(id) { it.npcs.createAtLocation(locationId, new) }
        call.respond(HttpStatusCode.Created, npc.toDto())
    }

    /*
     * The long texts that mention an entity, the most recently changed first, one row per text.
     * Information items also about the entity are left out: they show in its information list.
     *
     * A sheet that mentions the entity in two fields has two rows.
     *
     * Tag: Links
     *
     * Responses:
     *  - 200 application/json The texts; empty when nothing mentions the entity.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or entity.
     */
    get("/api/campaigns/{campaignId}/entities/{entityId}/mentioned-in") {
        val id = call.campaignIdOrNotFound()
        val entityId = call.entityIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.mentionedIn(entityId) }.map { it.toDto() })
    }

    /*
     * The entity with an id, whatever its type. A mention holds only the id, so the web asks here which sheet
     * to open.
     *
     * Tag: Links
     *
     * Responses:
     *  - 200 application/json The entity: its type, id, name and disambiguator.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or entity.
     */
    get("/api/campaigns/{campaignId}/entities/{entityId}") {
        val id = call.campaignIdOrNotFound()
        val entityId = call.entityIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.findEntity(entityId) }.toMentionSourceDto())
    }
}
