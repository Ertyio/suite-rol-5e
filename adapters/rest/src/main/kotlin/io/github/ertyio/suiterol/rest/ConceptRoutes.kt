// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.concepts.application.NewWorldConcept
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.json.JsonObject

/** Routes of the concepts of a campaign (spec 014 FR-001 to FR-004); errors are mapped by [installProblemDetails]. */
fun Route.conceptRoutes(gateway: CampaignGateway) {
    /*
     * The concepts of the campaign, ordered alphabetically ignoring case and accents.
     *
     * Tag: Concepts
     *
     * Parameters:
     *  - value [query] A type to keep; repeat it for several: the entities that have any of them, ignoring case
     *    and accents. Absent keeps every one.
     *
     * Responses:
     *  - 200 application/json The concepts as id, name and disambiguator.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/concepts") {
        val id = call.campaignIdOrNotFound()
        val values = call.valueParameters()
        call.respond(
            gateway.inCampaign(id) {
                it.concepts
                    .list()
                    .classifiedBy(it.listFilters.concepts, values) { concept -> concept.id }
                    .map { concept -> concept.toDto() }
            },
        )
    }

    /*
     * Create a concept; only the name is required. A name equal (ignoring case, accents and extra spaces) to
     * another concept's is refused unless a disambiguator that is not yet used with that name is given.
     *
     * Tag: Concepts
     *
     * Responses:
     *  - 201 application/json [WorldConceptDto] The created concept.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/concepts") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveEntityBody<CreateWorldConceptRequest>()
        val new =
            NewWorldConcept(body.name, body.disambiguator, body.description, body.types.orEmpty(), body.secret)
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.concepts.create(new) }.toDto())
    }

    /*
     * Get a concept with its whole sheet.
     *
     * Tag: Concepts
     *
     * Responses:
     *  - 200 application/json [WorldConceptDto] The concept.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or concept.
     */
    get("/api/campaigns/{campaignId}/concepts/{conceptId}") {
        val id = call.campaignIdOrNotFound()
        val conceptId = call.conceptIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.concepts.get(conceptId) }.toDto())
    }

    /*
     * Change a concept. The body is a JSON object with optional `name`, `disambiguator`, `description`,
     * `types` and `secret`: an absent member is unchanged and `null` clears it.
     *
     * Tag: Concepts
     *
     * Responses:
     *  - 200 application/json [WorldConceptDto] The updated concept.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or concept.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    patch("/api/campaigns/{campaignId}/concepts/{conceptId}") {
        val id = call.campaignIdOrNotFound()
        val conceptId = call.conceptIdOrNotFound()
        val changes = call.receiveEntityBody<JsonObject>().toWorldConceptChanges()
        call.respond(gateway.inCampaign(id) { it.concepts.update(conceptId, changes) }.toDto())
    }

    /*
     * The starting concept types and those already used in the campaign that start with `prefix` (ignoring case and
     * accents): the ten starting ones first, in their order, then the used ones sorted; at most 20.
     *
     * Tag: Concepts
     *
     * Parameters:
     *  - prefix [query] The typed text; empty or absent suggests the first types.
     *
     * Responses:
     *  - 200 application/json The types.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/concept-types") {
        val id = call.campaignIdOrNotFound()
        val prefix = call.request.queryParameters["prefix"].orEmpty()
        call.respond(gateway.inCampaign(id) { it.concepts.typeSuggestions(prefix) })
    }
}
