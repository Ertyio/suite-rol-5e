// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.put

/**
 * Routes of the attitudes, memberships, "opera en" and highlights (FR-004, FR-010 to FR-015, FR-025). Errors are
 * mapped by [installProblemDetails].
 */
fun Route.relationRoutes(gateway: CampaignGateway) {
    attitudeRoutes(gateway)
    membershipRoutes(gateway)
    operatesInRoutes(gateway)
    highlightRoutes(gateway)
}

private fun Route.attitudeRoutes(gateway: CampaignGateway) {
    /*
     * Set an NPC's attitude towards a PC, with an optional note. There is at most one attitude per NPC and PC:
     * setting it again replaces the value and the note. A note without a value is refused.
     *
     * Tag: Attitudes
     *
     * Responses:
     *  - 200 application/json [AttitudeOfNpcDto] The stored attitude.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: no value, an unknown value or a
     *    note over 500 characters.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, NPC or PC.
     */
    put("/api/campaigns/{campaignId}/npcs/{npcId}/attitudes/{pcId}") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        // Received here, not through receiveEntityBody: the OpenAPI plugin must see the body type.
        val body =
            try {
                call.receive<SetAttitudeRequest>()
            } catch (_: Exception) {
                throw MalformedBody()
            }
        val value =
            body.value?.let { text -> AttitudeValue.entries.firstOrNull { it.name == text } ?: throw MalformedBody() }
        val attitude = gateway.inCampaign(id) { it.links.setAttitude(npcId, pcId, value, body.note) }
        call.respond(attitude.toDto())
    }

    /*
     * Set an NPC's attitude towards a PC back to "Sin indicar": the attitude, its note and its highlights are
     * deleted. Removing one that does not exist changes nothing.
     *
     * Tag: Attitudes
     *
     * Responses:
     *  - 204 The NPC has no attitude towards the PC.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/npcs/{npcId}/attitudes/{pcId}") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        gateway.inCampaign(id) { it.links.removeAttitude(npcId, pcId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The attitudes of an NPC, one per PC it has an attitude towards: those towards active PCs first, then those
     * towards inactive PCs, each group by PC name.
     *
     * Tag: Attitudes
     *
     * Responses:
     *  - 200 application/json The attitudes.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    get("/api/campaigns/{campaignId}/npcs/{npcId}/attitudes") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.attitudesOfNpc(npcId) }.map { it.toDto() })
    }

    /*
     * The attitudes of NPCs towards a PC, ordered by NPC name, each with the PC's highlight flag.
     *
     * Tag: Attitudes
     *
     * Responses:
     *  - 200 application/json The attitudes.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}/attitudes") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.attitudesTowardsPc(pcId) }.map { it.toDto() })
    }
}

private fun Route.membershipRoutes(gateway: CampaignGateway) {
    /*
     * Make an NPC or a PC a member of an organization; the member's type is resolved from its id. Doing it again
     * changes nothing.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 204 The NPC or PC is a member.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or organization, or an id that
     *    is neither an NPC nor a PC.
     */
    put("/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        val memberId = call.pathIdOrNotFound("memberId")
        gateway.inCampaign(id) { it.links.addMember(organizationId, memberId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Remove a member from an organization. Removing one that is not a member changes nothing.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 204 The NPC or PC is not a member.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/organizations/{organizationId}/members/{memberId}") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        val memberId = call.pathIdOrNotFound("memberId")
        gateway.inCampaign(id) { it.links.removeMember(organizationId, memberId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The members of an organization: NPCs first, then active PCs, then inactive PCs, each group by name.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 200 application/json The members.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or organization.
     */
    get("/api/campaigns/{campaignId}/organizations/{organizationId}/members") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.membersOfOrganization(organizationId) }.map { it.toDto() })
    }

    /*
     * The organizations an NPC belongs to, by name.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 200 application/json The organizations.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    get("/api/campaigns/{campaignId}/npcs/{npcId}/organizations") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.organizationsOfNpc(npcId) }.map { it.toDto() })
    }

    /*
     * The organizations a PC belongs to, by name, each with its type tags, its description (never its secret part)
     * and the PC's highlight flag.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 200 application/json The organizations.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}/organizations") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.organizationsOfPc(pcId) }.map { it.toDto() })
    }
}

private fun Route.operatesInRoutes(gateway: CampaignGateway) {
    /*
     * Say that an organization operates in a location. Doing it again changes nothing.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 204 The organization operates in the location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, organization or location.
     */
    put("/api/campaigns/{campaignId}/organizations/{organizationId}/locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        gateway.inCampaign(id) { it.links.addOperatesIn(organizationId, locationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Say that an organization no longer operates in a location. Removing a link that does not exist changes
     * nothing.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 204 The organization does not operate in the location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/organizations/{organizationId}/locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        gateway.inCampaign(id) { it.links.removeOperatesIn(organizationId, locationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The locations where an organization operates, ordered by name, each with its path.
     *
     * Tag: Memberships
     *
     * Responses:
     *  - 200 application/json The locations, each with its path.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or organization.
     */
    get("/api/campaigns/{campaignId}/organizations/{organizationId}/locations") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.locationsOfOrganization(organizationId) }.map { it.toDto() })
    }

    /*
     * The organizations operating in a location; with `includeContained=true` also those of every location below
     * it, one entry per location where the organization operates.
     *
     * Tag: Memberships
     *
     * Parameters:
     *  - includeContained [query] `true` or `false` (the default).
     *
     * Responses:
     *  - 200 application/json The organizations, each with its location and relative path.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: `includeContained` is not a boolean.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     */
    get("/api/campaigns/{campaignId}/locations/{locationId}/organizations") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val includeContained =
            when (val text = call.request.queryParameters["includeContained"]) {
                null -> false
                else -> text.toBooleanStrictOrNull() ?: throw MalformedBody()
            }
        val found = gateway.inCampaign(id) { it.links.organizationsOfLocation(locationId, includeContained) }
        call.respond(found.map { it.toDto() })
    }
}

private fun Route.highlightRoutes(gateway: CampaignGateway) {
    /*
     * Mark a relation of a PC (an attitude towards it or one of its memberships) as highlighted. Doing it again
     * changes nothing. The highlight belongs to the PC: the NPC or organization at the other end is not marked.
     *
     * Tag: Highlights
     *
     * Responses:
     *  - 204 The relation is highlighted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC, or a link that does not
     *    have the PC as an end.
     */
    put("/api/campaigns/{campaignId}/player-characters/{pcId}/highlights/{linkId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        val linkId = call.pathIdOrNotFound("linkId")
        gateway.inCampaign(id) { it.links.highlightRelation(pcId, linkId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Remove the highlight of a relation of a PC. Removing one that is not highlighted, or of a link that no longer
     * exists, changes nothing.
     *
     * Tag: Highlights
     *
     * Responses:
     *  - 204 The relation is not highlighted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC, or a link that does not
     *    have the PC as an end.
     */
    delete("/api/campaigns/{campaignId}/player-characters/{pcId}/highlights/{linkId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        val linkId = call.pathIdOrNotFound("linkId")
        gateway.inCampaign(id) { it.links.unhighlightRelation(pcId, linkId) }
        call.respond(HttpStatusCode.NoContent)
    }
}
