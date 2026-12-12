// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.put

/** The body of a `PUT`, received here (not through `receiveEntityBody`) so the OpenAPI plugin sees its type. */
private suspend fun ApplicationCall.receiveQuantityBody(): LinkQuantityBody =
    try {
        receive<LinkQuantityBody>()
    } catch (_: Exception) {
        throw MalformedBody()
    }

/** Routes of "Tiene" and "Está en" (spec 016 FR-009 to FR-019). Errors are mapped by [installProblemDetails]. */
fun Route.holdingRoutes(gateway: CampaignGateway) {
    holdsRoutes(gateway)
    locatedInRoutes(gateway)
}

private fun Route.holdsRoutes(gateway: CampaignGateway) {
    /*
     * Say that a PC or an NPC has an object, with an optional quantity and unit. A pair admits one "Tiene": doing it
     * again replaces its quantity and unit (a body without them clears them). Nothing else changes: no location is
     * given to the object.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 204 The PC or NPC has the object.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a `quantity` that is not a positive
     *    decimal with a point of up to 12 digits before it and 6 after, or a `unit` over 20 characters. Nothing is
     *    saved.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or object, or a holder that is
     *    neither a PC nor an NPC.
     */
    put("/api/campaigns/{campaignId}/items/{itemId}/holders/{holderId}") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        val holderId = call.pathIdOrNotFound("holderId")
        val body = call.receiveQuantityBody()
        gateway.inCampaign(id) { it.links.setHolding(itemId, holderId, body.quantity, body.unit) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Say that a PC or an NPC no longer has an object; the object stays. Removing one that is not held changes
     * nothing.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 204 The PC or NPC does not have the object.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/items/{itemId}/holders/{holderId}") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        val holderId = call.pathIdOrNotFound("holderId")
        gateway.inCampaign(id) { it.links.removeHolding(itemId, holderId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The PCs and NPCs that have an object, mixed, by name ignoring case and accents, each with its quantity and
     * unit. Nothing is added up.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 200 application/json The holders.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or object.
     */
    get("/api/campaigns/{campaignId}/items/{itemId}/holders") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.holdersOfItem(itemId) }.map { it.toDto() })
    }

    /*
     * The objects an NPC has, by object name, each with its quantity and unit.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 200 application/json The inventory.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    get("/api/campaigns/{campaignId}/npcs/{npcId}/items") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.inventoryOfNpc(npcId) }.map { it.toDto() })
    }

    /*
     * The objects a PC has, by object name, each with its quantity and unit.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 200 application/json The inventory.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}/items") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.inventoryOfPc(pcId) }.map { it.toDto() })
    }
}

private fun Route.locatedInRoutes(gateway: CampaignGateway) {
    /*
     * Say that an object is in a location, with an optional quantity and unit. A pair admits one "Está en": doing it
     * again replaces its quantity and unit (a body without them clears them). An object may be in several locations.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 204 The object is in the location.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a `quantity` that is not a positive
     *    decimal with a point of up to 12 digits before it and 6 after, or a `unit` over 20 characters. Nothing is
     *    saved.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, object or location.
     */
    put("/api/campaigns/{campaignId}/items/{itemId}/locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val body = call.receiveQuantityBody()
        gateway.inCampaign(id) { it.links.setLocatedIn(itemId, locationId, body.quantity, body.unit) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Say that an object is no longer in a location. Removing a link that does not exist changes nothing.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 204 The object is not in the location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    delete("/api/campaigns/{campaignId}/items/{itemId}/locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        gateway.inCampaign(id) { it.links.removeLocatedIn(itemId, locationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The locations where an object is, by name, each with its path and its quantity and unit.
     *
     * Tag: Holdings
     *
     * Responses:
     *  - 200 application/json The locations.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or object.
     */
    get("/api/campaigns/{campaignId}/items/{itemId}/locations") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.locationsOfItem(itemId) }.map { it.toDto() })
    }

    /*
     * The objects in a location; with `includeContained=true` also those of every location below it, one entry per
     * location where the object is (quantities are never added up).
     *
     * Tag: Holdings
     *
     * Parameters:
     *  - includeContained [query] `true` or `false` (the default).
     *
     * Responses:
     *  - 200 application/json The objects, each with its location, relative path, quantity and unit.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: `includeContained` is not a boolean.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     */
    get("/api/campaigns/{campaignId}/locations/{locationId}/items") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val includeContained =
            when (val text = call.request.queryParameters["includeContained"]) {
                null -> false
                else -> text.toBooleanStrictOrNull() ?: throw MalformedBody()
            }
        call.respond(
            gateway.inCampaign(id) { it.links.itemsOfLocation(locationId, includeContained) }.map { it.toDto() },
        )
    }
}
