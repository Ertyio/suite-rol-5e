// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import kotlinx.serialization.json.JsonObject

/** Routes of the player characters of a campaign (FR-001 to FR-003); errors are mapped by [installProblemDetails]. */
fun Route.playerCharacterRoutes(gateway: CampaignGateway) {
    /*
     * The player characters of the campaign, active or not, ordered alphabetically ignoring case and accents.
     *
     * Tag: Player characters
     *
     * Parameters:
     *  - value [query] A role (a text role or the name of a class or trade) to keep; repeat it for several: the
     *    entities that have any of them, ignoring case and accents. Absent keeps every one.
     *
     * Responses:
     *  - 200 application/json The PCs as id, name, disambiguator, player and active.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/player-characters") {
        val id = call.campaignIdOrNotFound()
        val values = call.valueParameters()
        call.respond(
            gateway.inCampaign(id) {
                it.playerCharacters
                    .list()
                    .classifiedBy(it.listFilters.playerCharacters, values) { pc -> pc.id }
                    .map { pc -> pc.toDto() }
            },
        )
    }

    /*
     * Create an active player character; only the name is required. A name equal (ignoring case, accents and extra
     * spaces) to another PC's is refused unless a disambiguator that is not yet used with that name is given.
     *
     * Tag: Player characters
     *
     * Responses:
     *  - 201 application/json [PlayerCharacterDto] The created PC.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/player-characters") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveEntityBody<CreatePlayerCharacterRequest>()
        val new = NewPc(body.name, body.disambiguator, body.player, body.description, body.bonds, body.roles.orEmpty())
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.playerCharacters.create(new) }.toDto())
    }

    /*
     * Get a player character with its whole sheet.
     *
     * Tag: Player characters
     *
     * Responses:
     *  - 200 application/json [PlayerCharacterDto] The PC.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.playerCharacters.get(pcId) }.toDto())
    }

    /*
     * Change a player character. The body is a JSON object with optional `name`, `disambiguator`, `player`,
     * `description`, `bonds`, `roles` and `active`: an absent member is unchanged and `null` clears it (not `active`).
     *
     * Tag: Player characters
     *
     * Responses:
     *  - 200 application/json [PlayerCharacterDto] The updated PC.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    patch("/api/campaigns/{campaignId}/player-characters/{pcId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        val changes = call.receiveEntityBody<JsonObject>().toPcChanges()
        call.respond(gateway.inCampaign(id) { it.playerCharacters.update(pcId, changes) }.toDto())
    }

    /*
     * Set or replace the portrait of a player character with an image of the campaign. It changes neither the PC's
     * last change nor its search document.
     *
     * Tag: Player characters
     *
     * Responses:
     *  - 204 The image is the PC's portrait.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the body has no valid `imageId`.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, PC or image of the campaign.
     */
    put("/api/campaigns/{campaignId}/player-characters/{pcId}/portrait") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        val body = call.receiveEntityBody<PortraitRequest>()
        val imageId = body.imageId?.asBodyId() ?: throw MalformedBody()
        gateway.inCampaign(id) { it.playerCharacters.setPortrait(pcId, imageId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Remove the portrait of a player character; the image stays in the campaign. Removing one the PC does not have
     * changes nothing.
     *
     * Tag: Player characters
     *
     * Responses:
     *  - 204 The PC has no portrait.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    delete("/api/campaigns/{campaignId}/player-characters/{pcId}/portrait") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        gateway.inCampaign(id) { it.playerCharacters.removePortrait(pcId) }
        call.respond(HttpStatusCode.NoContent)
    }
}
