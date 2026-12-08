// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.domain.PcAtLocation
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

private fun PcAtLocation.toDto() =
    PcAtLocationDto(
        PlayerCharacterRefDto(
            pc.ref.id.toString(),
            pc.name,
            pc.disambiguator,
            null,
            !pc.inactive,
            pc.portraitImageId?.toString(),
        ),
        location.toEntityRefDto(),
        relativePath.map { it.toEntityRefDto() },
    )

private fun ApplicationCall.characterId(
    type: EntityType,
    parameter: String,
): EntityRef =
    parameters[parameter]?.let { runCatching { Uuid.parse(it) }.getOrNull() }?.let { EntityRef(type, it) }
        ?: throw MalformedPathId(parameter)

/** A PC that knows a location. */
@Serializable
data class PcAtLocationDto(
    val pc: PlayerCharacterRefDto,
    /** The location the PC knows. */
    val location: EntityRefDto,
    /** From just below the location that was asked for down to [location]; empty when it is the same one. */
    val relativePath: List<EntityRefDto>,
)

/**
 * Routes of the roles and known locations of characters (spec 008 FR-002, FR-005 to FR-007, FR-013); errors are mapped
 * by [installProblemDetails].
 */
fun Route.characterRoutes(gateway: CampaignGateway) {
    pcRoleRoutes(gateway)
    pcLocationRoutes(gateway)
    pcClassRoutes(gateway)
    npcClassRoutes(gateway)
    classHolderRoutes(gateway)
}

private fun Route.pcRoleRoutes(gateway: CampaignGateway) {
    /*
     * Roles already used by the PCs and the NPCs of the campaign that start with `prefix` (ignoring case and accents),
     * sorted, at most 20.
     *
     * Tag: Player characters
     *
     * Parameters:
     *  - prefix [query] The typed text; empty or absent suggests the first roles.
     *
     * Responses:
     *  - 200 application/json The roles.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/player-characters/roles") {
        val id = call.campaignIdOrNotFound()
        val prefix = call.request.queryParameters["prefix"].orEmpty()
        call.respond(gateway.inCampaign(id) { it.playerCharacters.roleSuggestions(prefix) })
    }
}

private fun Route.pcLocationRoutes(gateway: CampaignGateway) {
    /*
     * Say that a PC knows a location. Doing it again changes nothing.
     *
     * Tag: Links
     *
     * Responses:
     *  - 204 The PC knows the location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, PC or location.
     */
    put("/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        gateway.inCampaign(id) { it.links.addPcFrequents(pcId, locationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Say that a PC no longer knows a location. Removing a link that does not exist changes nothing.
     *
     * Tag: Links
     *
     * Responses:
     *  - 204 The PC does not know the location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        gateway.inCampaign(id) { it.links.removePcFrequents(pcId, locationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The locations a PC knows, ordered alphabetically, each with its path.
     *
     * Tag: Links
     *
     * Responses:
     *  - 200 application/json The locations, each with its path.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}/frequented-locations") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.pcFrequents(pcId) }.map { it.toDto() })
    }

    /*
     * The PCs that know a location; with `includeContained=true` also those of every location below it, one entry per
     * location the PC knows. Inactive PCs are listed.
     *
     * Tag: Links
     *
     * Parameters:
     *  - includeContained [query] `true` or `false` (the default).
     *
     * Responses:
     *  - 200 application/json The PCs, each with its location and relative path.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: `includeContained` is not a boolean.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     */
    get("/api/campaigns/{campaignId}/locations/{locationId}/player-characters") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val includeContained =
            when (val text = call.request.queryParameters["includeContained"]) {
                null -> false
                else -> text.toBooleanStrictOrNull() ?: throw MalformedBody()
            }
        val found = gateway.inCampaign(id) { it.links.pcsAtLocation(locationId, includeContained) }
        call.respond(found.map { it.toDto() })
    }
}

private fun Route.pcClassRoutes(gateway: CampaignGateway) {
    /*
     * Give a class or trade to a PC. Doing it again changes nothing.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 204 The PC has the class.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, PC or class.
     */
    put("/api/campaigns/{campaignId}/player-characters/{pcId}/classes/{classId}") {
        val id = call.campaignIdOrNotFound()
        val pc = call.characterId(EntityType.PC, "pcId")
        val classId = call.classIdOrNotFound()
        gateway.inCampaign(id) { it.links.setClass(pc, classId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Take a class or trade from a PC; only the link goes. Removing one the PC does not have changes nothing.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 204 The PC does not have the class.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/player-characters/{pcId}/classes/{classId}") {
        val id = call.campaignIdOrNotFound()
        val pc = call.characterId(EntityType.PC, "pcId")
        val classId = call.classIdOrNotFound()
        gateway.inCampaign(id) { it.links.unsetClass(pc, classId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The classes and trades of a PC, ordered alphabetically.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 200 application/json The classes as id and name.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}/classes") {
        val id = call.campaignIdOrNotFound()
        val pc = call.characterId(EntityType.PC, "pcId")
        call.respond(gateway.inCampaign(id) { it.links.classesOf(pc) }.map { it.toClassRefDto() })
    }
}

private fun Route.npcClassRoutes(gateway: CampaignGateway) {
    /*
     * Give a class or trade to an NPC. Doing it again changes nothing. An NPC has no common knowledge to update.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 204 The NPC has the class.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, NPC or class.
     */
    put("/api/campaigns/{campaignId}/npcs/{npcId}/classes/{classId}") {
        val id = call.campaignIdOrNotFound()
        val npc = call.characterId(EntityType.NPC, "npcId")
        val classId = call.classIdOrNotFound()
        gateway.inCampaign(id) { it.links.setClass(npc, classId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Take a class or trade from an NPC; only the link goes. Removing one the NPC does not have changes nothing.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 204 The NPC does not have the class.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/npcs/{npcId}/classes/{classId}") {
        val id = call.campaignIdOrNotFound()
        val npc = call.characterId(EntityType.NPC, "npcId")
        val classId = call.classIdOrNotFound()
        gateway.inCampaign(id) { it.links.unsetClass(npc, classId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The classes and trades of an NPC, ordered alphabetically.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 200 application/json The classes as id and name.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    get("/api/campaigns/{campaignId}/npcs/{npcId}/classes") {
        val id = call.campaignIdOrNotFound()
        val npc = call.characterId(EntityType.NPC, "npcId")
        call.respond(gateway.inCampaign(id) { it.links.classesOf(npc) }.map { it.toClassRefDto() })
    }
}

private fun Route.classHolderRoutes(gateway: CampaignGateway) {
    /*
     * The PCs and NPCs that have a class or trade, ordered alphabetically.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 200 application/json The holders: id, type (`PC` or `NPC`), name and disambiguator.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or class.
     */
    get("/api/campaigns/{campaignId}/character-classes/{classId}/holders") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.classHolders(classId) }.map { it.toHolderDto() })
    }

    /*
     * Copy the block of every class of a PC that has one: it adds the copy of a class that has none and updates one
     * that is outdated; a copy that is up to date is left as it is. Classes without a block are skipped.
     *
     * Tag: Common knowledge
     *
     * Responses:
     *  - 200 application/json [PcCommonKnowledgeDto] The copies and the sources, as `GET` returns them.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    post("/api/campaigns/{campaignId}/player-characters/{pcId}/common-knowledge/classes") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.knowledge.updatePcClasses(pcId) }.toDto())
    }
}
