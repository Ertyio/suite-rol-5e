// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.items.application.NewItem
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.json.JsonObject

/** Routes of the objects of a campaign (spec 016 FR-001 to FR-004); errors are mapped by [installProblemDetails]. */
fun Route.itemRoutes(gateway: CampaignGateway) {
    /*
     * The objects of the campaign, ordered alphabetically ignoring case and accents.
     *
     * Tag: Items
     *
     * Parameters:
     *  - value [query] A type to keep; repeat it for several: the entities that have any of them, ignoring case
     *    and accents. Absent keeps every one.
     *
     * Responses:
     *  - 200 application/json The objects as id, name and disambiguator.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/items") {
        val id = call.campaignIdOrNotFound()
        val values = call.valueParameters()
        call.respond(
            gateway.inCampaign(id) {
                it.items
                    .list()
                    .classifiedBy(it.listFilters.items, values) { item -> item.id }
                    .map { item -> item.toDto() }
            },
        )
    }

    /*
     * Create an object; only the name is required. A name equal (ignoring case, accents and extra spaces) to
     * another object's is refused unless a disambiguator that is not yet used with that name is given.
     *
     * Tag: Items
     *
     * Responses:
     *  - 201 application/json [ItemDto] The created object.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/items") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveEntityBody<CreateItemRequest>()
        val new =
            NewItem(body.name, body.disambiguator, body.description, body.types.orEmpty(), body.secret)
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.items.create(new) }.toDto())
    }

    /*
     * Get an object with its whole sheet.
     *
     * Tag: Items
     *
     * Responses:
     *  - 200 application/json [ItemDto] The object.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or object.
     */
    get("/api/campaigns/{campaignId}/items/{itemId}") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.items.get(itemId) }.toDto())
    }

    /*
     * Change an object. The body is a JSON object with optional `name`, `disambiguator`, `description`,
     * `types` and `secret`: an absent member is unchanged and `null` clears it.
     *
     * Tag: Items
     *
     * Responses:
     *  - 200 application/json [ItemDto] The updated object.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or object.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    patch("/api/campaigns/{campaignId}/items/{itemId}") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        val changes = call.receiveEntityBody<JsonObject>().toItemChanges()
        call.respond(gateway.inCampaign(id) { it.items.update(itemId, changes) }.toDto())
    }

    /*
     * The starting object types and those already used in the campaign that start with `prefix` (ignoring case and
     * accents): the seven starting ones first, in their order, then the used ones sorted; at most 20.
     *
     * Tag: Items
     *
     * Parameters:
     *  - prefix [query] The typed text; empty or absent suggests the first types.
     *
     * Responses:
     *  - 200 application/json The types.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/item-types") {
        val id = call.campaignIdOrNotFound()
        val prefix = call.request.queryParameters["prefix"].orEmpty()
        call.respond(gateway.inCampaign(id) { it.items.typeSuggestions(prefix) })
    }
}
