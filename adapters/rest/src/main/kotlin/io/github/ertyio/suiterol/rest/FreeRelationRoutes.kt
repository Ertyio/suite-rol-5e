// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.json.JsonObject

/** Routes of the free relations between entities (spec 009); errors are mapped by [installProblemDetails]. */
@Suppress("LongMethod")
fun Route.freeRelationRoutes(gateway: CampaignGateway) {
    /*
     * The rows of the relations section. Each free relation is a row with the typed links of the same pair as chips,
     * and a typed link without a free relation is a row of its own. Highlighted free rows come first, then current and
     * unspecified, future and past; inside each group the most recently changed first (a typed-only row counts as
     * unspecified and is dated by its link). With `entityId` only the rows of that entity, in either direction; with
     * `otherEntityId` too, only those between the two. A contradictory filter gives an empty list.
     *
     * Tag: Relations
     *
     * Parameters:
     *  - entityId [query] Only the rows that start or end at this entity.
     *  - otherEntityId [query] Together with `entityId`, only those between the two entities.
     *  - category [query] Only the free relations with this category, ignoring case and accents.
     *  - typedKind [query] Only typed links of this kind, each in its own row.
     *  - validity [query] `CURRENT`, `PAST`, `FUTURE` or `UNSPECIFIED`; typed-only rows count as `UNSPECIFIED`.
     *  - kind [query] `ALL` (the default), `FREE` (free relations without chips) or `TYPED` (typed links only).
     *
     * Responses:
     *  - 200 application/json The rows, in the order above.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a filter value is not valid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or filtered entity.
     */
    get("/api/campaigns/{campaignId}/relations") {
        val id = call.campaignIdOrNotFound()
        val filter = call.relationRowFilter()
        call.respond(gateway.inCampaign(id) { it.freeRelations.rows(filter) }.map { it.toDto() })
    }

    /*
     * Create a free relation between two different entities of any type. The same ends, direction and label (ignoring
     * case and accents) cannot repeat; the opposite direction is another relation.
     *
     * Tag: Relations
     *
     * Responses:
     *  - 201 application/json [FreeRelationDto] The created relation.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid; or
     *    [ProblemDetail] `same-entity`: both ends are one entity.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or end.
     *  - 409 application/problem+json [ProblemDetail] `duplicate-relation`: the relation already exists.
     */
    post("/api/campaigns/{campaignId}/relations") {
        val id = call.campaignIdOrNotFound()
        val data = call.receiveEntityBody<CreateFreeRelationRequest>().toNewRelation()
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.freeRelations.create(data) }.toDto())
    }

    /*
     * Get a free relation.
     *
     * Tag: Relations
     *
     * Responses:
     *  - 200 application/json [FreeRelationDto] The relation.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or relation.
     */
    get("/api/campaigns/{campaignId}/relations/{relationId}") {
        val id = call.campaignIdOrNotFound()
        val relationId = call.relationIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.freeRelations.get(relationId) }.toDto())
    }

    /*
     * Edit a free relation. The body is a JSON object with any of `label`, `inverseLabel` (empty removes it),
     * `categories`, `validity`, `draft`, `description` (empty removes it), `highlighted` and `invert: true`, which
     * reads the relation from the other end: it swaps source and target, and the label with the inverse label.
     * An absent member is unchanged.
     *
     * Tag: Relations
     *
     * Responses:
     *  - 200 application/json [FreeRelationDto] The updated relation.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 400 application/problem+json [ProblemDetail] `no-inverse-label`: `invert` on a relation without inverse label.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or relation.
     *  - 409 application/problem+json [ProblemDetail] `duplicate-relation`: the edit repeats another relation.
     */
    patch("/api/campaigns/{campaignId}/relations/{relationId}") {
        val id = call.campaignIdOrNotFound()
        val relationId = call.relationIdOrNotFound()
        val changes = call.receiveEntityBody<JsonObject>().toFreeRelationPatch()
        call.respond(gateway.inCampaign(id) { it.freeRelations.update(relationId, changes) }.toDto())
    }

    /*
     * Delete a free relation; the two entities are not changed.
     *
     * Tag: Relations
     *
     * Responses:
     *  - 204 The relation is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or relation.
     */
    delete("/api/campaigns/{campaignId}/relations/{relationId}") {
        val id = call.campaignIdOrNotFound()
        val relationId = call.relationIdOrNotFound()
        gateway.inCampaign(id) { it.freeRelations.delete(relationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The labels and inverse labels in use that contain `q` (ignoring case and accents), most used first, at most 10.
     * Every label when `q` is empty.
     *
     * Tag: Relations
     *
     * Parameters:
     *  - q [query] The text to look for.
     *
     * Responses:
     *  - 200 application/json The suggestions as text, paired inverse and uses.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/relation-labels") {
        val id = call.campaignIdOrNotFound()
        val query = call.request.queryParameters["q"].orEmpty()
        call.respond(gateway.inCampaign(id) { it.freeRelations.labelSuggestions(query) }.map { it.toDto() })
    }

    /*
     * The suggested categories: the twelve usual ones, then the others used in the campaign, alphabetically.
     *
     * Tag: Relations
     *
     * Responses:
     *  - 200 application/json The categories, as a list of texts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/relation-categories") {
        val id = call.campaignIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.freeRelations.categorySuggestions() })
    }
}
