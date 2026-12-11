// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.json.JsonObject

/** Routes of the classes and trades of a campaign (spec 008 FR-001, spec 014 FR-015); errors are mapped by
 * [installProblemDetails]. */
fun Route.characterClassRoutes(gateway: CampaignGateway) {
    /*
     * The classes and trades of the campaign, ordered alphabetically ignoring case and accents.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 200 application/json The classes as id and name.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/character-classes") {
        val id = call.campaignIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.characterClasses.list().map { entry -> entry.toDto() } })
    }

    /*
     * Create a class or trade; only the name is required. A name equal (ignoring case, accents and extra spaces) to
     * another one's is refused.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 201 application/json [CharacterClassDto] The created class.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the name is missing or too long.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/character-classes") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveEntityBody<CreateCharacterClassRequest>()
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.characterClasses.create(body.name) }.toDto())
    }

    /*
     * Get a class or trade.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 200 application/json [CharacterClassDto] The class.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or class.
     */
    get("/api/campaigns/{campaignId}/character-classes/{classId}") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.characterClasses.get(classId) }.toDto())
    }

    /*
     * Change a class or trade. The body is a JSON object with an optional `name` and an optional `description` (at
     * most 10,000 characters, with mentions): a missing member is left as it is and a `null` description clears it.
     * The texts that mention the class carry its new name.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 200 application/json [CharacterClassDto] The updated class.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the name is empty or too long, or the
     *    description is too long.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or class.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    patch("/api/campaigns/{campaignId}/character-classes/{classId}") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        val changes = call.receiveEntityBody<JsonObject>().toCharacterClassChanges()
        call.respond(gateway.inCampaign(id) { it.characterClasses.update(classId, changes) }.toDto())
    }

    specializationRoutes(gateway)
}
