// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

/** Routes of the common knowledge blocks and copies (spec 008 FR-008 to FR-018); errors: [installProblemDetails]. */
fun Route.knowledgeRoutes(gateway: CampaignGateway) {
    /*
     * The common knowledge block of an organization, a location or a class, with the PCs that hold a copy of it and
     * the state of each copy.
     *
     * Tag: Common knowledge
     *
     * Responses:
     *  - 200 application/json [CommonKnowledgeBlockDto] The block; `text` is absent when the source has none.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the entity is of another type.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or source.
     */
    get("/api/campaigns/{campaignId}/common-knowledge/blocks/{sourceId}") {
        val id = call.campaignIdOrNotFound()
        val sourceId = call.sourceIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.knowledge.getBlock(sourceId) }.toDto())
    }

    /*
     * Write the common knowledge block of a source, with mentions in canonical form. A blank text deletes the block.
     * The copies of PCs do not change.
     *
     * Tag: Common knowledge
     *
     * Responses:
     *  - 200 application/json [CommonKnowledgeBlockDto] The block as stored.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the text is too long, or the entity is
     *    of another type.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or source.
     */
    put("/api/campaigns/{campaignId}/common-knowledge/blocks/{sourceId}") {
        val id = call.campaignIdOrNotFound()
        val sourceId = call.sourceIdOrNotFound()
        val body = call.receiveEntityBody<WriteBlockRequest>()
        call.respond(gateway.inCampaign(id) { it.knowledge.saveBlock(sourceId, body.text) }.toDto())
    }

    /*
     * Give the block of a source to several PCs: it adds the copy of a PC that has none and updates one that is
     * outdated; a copy that is up to date is left as it is. All or nothing.
     *
     * Tag: Common knowledge
     *
     * Responses:
     *  - 200 application/json [CommonKnowledgeBlockDto] The block with its assignees.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the ids are not valid, or the source
     *    is of another type.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, source or PC; nothing changes.
     *  - 409 application/problem+json [ProblemDetail] `no-common-knowledge`: the source has no block.
     */
    post("/api/campaigns/{campaignId}/common-knowledge/copies") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveEntityBody<CopyToPcsRequest>()
        val sourceId = body.sourceId.asBodyId()
        val pcIds = body.pcIds.map { it.asBodyId() }
        call.respond(gateway.inCampaign(id) { it.knowledge.copyToPcs(sourceId, pcIds) }.toDto())
    }

    /*
     * The common knowledge of a player character: its copies, by source name, with the current name of each source
     * (or its last name when it was deleted) and whether the copy is outdated; and the state of the related sources
     * that have a block.
     *
     * Tag: Common knowledge
     *
     * Responses:
     *  - 200 application/json [PcCommonKnowledgeDto] The copies and the sources.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}/common-knowledge") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.knowledge.pcCommonKnowledge(pcId) }.toDto())
    }

    /*
     * Remove the copy of a source from a player character.
     *
     * Tag: Common knowledge
     *
     * Responses:
     *  - 204 The copy is removed.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC, or the PC has no copy.
     */
    delete("/api/campaigns/{campaignId}/player-characters/{pcId}/common-knowledge/{sourceId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        val sourceId = call.sourceIdOrNotFound()
        gateway.inCampaign(id) { it.knowledge.removeCopy(pcId, sourceId) }
        call.respond(HttpStatusCode.NoContent)
    }
}
