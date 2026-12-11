// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import kotlinx.serialization.json.JsonObject

/** Routes of the information items of a campaign (spec 006); errors are mapped by [installProblemDetails]. */
fun Route.informationRoutes(gateway: CampaignGateway) {
    /*
     * The information items of the campaign, the most recently changed first. Every filter is optional and they
     * combine; an item changes when its title, text, a mark or a link changes.
     *
     * Tag: Information
     *
     * Parameters:
     *  - canon [query] `CANON` (not drafts) or `DRAFT` (drafts only); absent for both.
     *  - rumor [query] `true` for rumours only, `false` for no rumours; absent for both.
     *  - linked [query] `true` for items about some entity, `false` for items about none; absent for both.
     *  - entityId [query] Only the items about this PC, NPC, location, organization, class or concept.
     *
     * Responses:
     *  - 200 application/json The items, without their text.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a filter has an unknown value.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/information") {
        val id = call.campaignIdOrNotFound()
        val filter = call.infoFilter()
        call.respond(gateway.inCampaign(id) { it.information.list(filter).map { view -> view.toRowDto() } })
    }

    /*
     * Create an information item from its text alone; it starts as canon and not a rumour. With `aboutEntityId` it is
     * created already about that entity.
     *
     * Tag: Information
     *
     * Responses:
     *  - 201 application/json [InfoItemDto] The created item.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: blank text or a field too long.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or `aboutEntityId`; nothing
     *    is saved.
     */
    post("/api/campaigns/{campaignId}/information") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveEntityBody<CreateInfoItemRequest>()
        val new = NewInfoItem(body.text, body.title, body.aboutEntityId?.toAboutEntityId())
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.information.create(new) }.toDto())
    }

    /*
     * Get an information item with its text and the entities it is about.
     *
     * Tag: Information
     *
     * Responses:
     *  - 200 application/json [InfoItemDto] The item.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or item.
     */
    get("/api/campaigns/{campaignId}/information/{infoId}") {
        val id = call.campaignIdOrNotFound()
        val infoId = call.infoIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.information.get(infoId) }.toDto())
    }

    /*
     * Change an information item. The body is a JSON object with optional `title`, `text`, `draft` and `rumor`: an
     * absent member is unchanged and `title: null` clears the title. Marks and links never change by themselves.
     *
     * Tag: Information
     *
     * Responses:
     *  - 200 application/json [InfoItemDto] The updated item.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the text is blank or a field is invalid;
     *    the stored item is unchanged.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or item.
     */
    patch("/api/campaigns/{campaignId}/information/{infoId}") {
        val id = call.campaignIdOrNotFound()
        val infoId = call.infoIdOrNotFound()
        val changes = call.receiveEntityBody<JsonObject>().toInfoItemChanges()
        call.respond(gateway.inCampaign(id) { it.information.update(infoId, changes) }.toDto())
    }

    /*
     * Delete an information item, its links and its search document. The entities it was about are not changed.
     *
     * Tag: Information
     *
     * Responses:
     *  - 204 The item is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or item.
     */
    delete("/api/campaigns/{campaignId}/information/{infoId}") {
        val id = call.campaignIdOrNotFound()
        val infoId = call.infoIdOrNotFound()
        gateway.inCampaign(id) { it.information.delete(infoId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Say that an information item is about a PC, NPC, location, organization, class or world concept. Doing it
     * again changes nothing. A new link moves the item to the top of the view and keeps its marks.
     *
     * Tag: Information
     *
     * Responses:
     *  - 204 The item is about the entity.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or item, or the id is not a PC,
     *    NPC, location, organization, class or world concept of the campaign.
     */
    put("/api/campaigns/{campaignId}/information/{infoId}/about/{entityId}") {
        val id = call.campaignIdOrNotFound()
        val infoId = call.infoIdOrNotFound()
        val entityId = call.entityIdOrNotFound()
        gateway.inCampaign(id) { it.information.link(infoId, entityId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Remove the link between an information item and an entity. Removing a link that does not exist changes nothing.
     *
     * Tag: Information
     *
     * Responses:
     *  - 204 The item is not about the entity.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or item.
     */
    delete("/api/campaigns/{campaignId}/information/{infoId}/about/{entityId}") {
        val id = call.campaignIdOrNotFound()
        val infoId = call.infoIdOrNotFound()
        val entityId = call.entityIdOrNotFound()
        gateway.inCampaign(id) { it.information.unlink(infoId, entityId) }
        call.respond(HttpStatusCode.NoContent)
    }
}
