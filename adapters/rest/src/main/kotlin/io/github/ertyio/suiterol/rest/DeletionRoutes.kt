// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassImpact
import io.github.ertyio.suiterol.features.information.application.InfoImpact
import io.github.ertyio.suiterol.features.locations.application.ContainedChoiceRequired
import io.github.ertyio.suiterol.features.locations.application.ContainedMode
import io.github.ertyio.suiterol.features.locations.application.LocationImpact
import io.github.ertyio.suiterol.features.npcs.application.NpcImpact
import io.github.ertyio.suiterol.features.organizations.application.OrganizationImpact
import io.github.ertyio.suiterol.features.playercharacters.application.PcImpact
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/** The number of links of each kind that deleting an entity removes (FR-011); zero for kinds its type cannot have. */
@Serializable
data class LinkCountsDto(
    val memberships: Int,
    val attitudes: Int,
    val frequents: Int,
    val operatesIn: Int,
    val about: Int,
    val highlights: Int,
    /** Classes only: the characters that have it as a role (spec 008 FR-004); 0 for other types. */
    val roles: Int,
    /** The free relations of the entity, in either direction (spec 009 FR-019); every type has them. */
    val freeRelations: Int,
    /** Classes only: the specialization links in either direction (spec 014 FR-020); 0 for other types. */
    val specializations: Int,
    /** Classes only: the information items about it, which stay (spec 014 FR-014); 0 for other types. */
    val informationItems: Int,
    /** NPCs and PCs: the objects they have; locations: the objects in them (spec 016 FR-019); 0 for other types. */
    val items: Int = 0,
)

/** What deleting an entity takes with it. */
@Serializable
data class DeletionImpactDto(
    /** The name shown for the entity. */
    val name: String,
    val links: LinkCountsDto,
    /** The long texts of other entities that mention it; they keep its last name as plain text. */
    val mentionedIn: Int,
    /**
     * Sources (organizations, locations, classes, concepts): how many PCs keep a copy of their common knowledge,
     * which survives the deletion. PCs: how many copies are deleted with them. 0 for other types (spec 008 FR-020).
     */
    val commonKnowledgeCopies: Int,
    /** Locations only: how many locations are inside it, at every level; absent for other types. */
    val contained: Int? = null,
)

@Suppress("LongParameterList")
private fun impact(
    name: String,
    memberships: Int,
    attitudes: Int,
    frequents: Int,
    operatesIn: Int,
    about: Int,
    highlights: Int,
    mentionedIn: Int,
    contained: Int? = null,
    roles: Int = 0,
    copies: Int = 0,
    specializations: Int = 0,
    informationItems: Int = 0,
    items: Int = 0,
) = DeletionImpactDto(
    name,
    LinkCountsDto(
        memberships,
        attitudes,
        frequents,
        operatesIn,
        about,
        highlights,
        roles,
        freeRelations = 0,
        specializations = specializations,
        informationItems = informationItems,
        items = items,
    ),
    mentionedIn,
    copies,
    contained,
)

private fun NpcImpact.toDto() =
    with(ties) {
        impact(name, memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn, items = items)
    }

private fun PcImpact.toDto() =
    with(ties) {
        impact(
            name,
            memberships,
            attitudes,
            frequents,
            operatesIn,
            about,
            highlights,
            mentionedIn,
            copies = copies,
            items = items,
        )
    }

private fun OrganizationImpact.toDto() =
    with(ties) {
        impact(name, memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn, copies = copiesKept)
    }

private fun CharacterClassImpact.toDto() =
    with(ties) {
        impact(
            name,
            0,
            0,
            0,
            0,
            0,
            0,
            mentionedIn,
            roles = roles,
            copies = copiesKept,
            specializations = specializations,
            informationItems = informationItems,
        )
    }

private fun InfoImpact.toDto() =
    with(ties) { impact(name, memberships, attitudes, frequents, operatesIn, about, highlights, mentionedIn) }

private fun LocationImpact.toDto() =
    with(ties) {
        impact(
            name,
            memberships,
            attitudes,
            frequents,
            operatesIn,
            about,
            highlights,
            mentionedIn,
            contained,
            copies = copiesKept,
            items = items,
        )
    }

/** The `contained` query parameter: `delete` or `moveUp`; absent is null, anything else is `validation-failed`. */
private fun ApplicationCall.containedParameter(): ContainedMode? =
    when (request.queryParameters["contained"]) {
        null -> null
        "delete" -> ContainedMode.DELETE
        "moveUp" -> ContainedMode.MOVE_UP
        else -> throw MalformedBody()
    }

/** Maps the deletion errors to problems (FR-014); called by [installProblemDetails]. */
internal fun StatusPagesConfig.deletionProblems() {
    exception<ContainedChoiceRequired> { call, _ ->
        val errors =
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("field", JsonPrimitive("contained"))
                        put("code", JsonPrimitive("required"))
                    },
                )
            }
        call.respondProblem(
            ProblemSlug.VALIDATION_FAILED,
            HttpStatusCode.BadRequest,
            extra = mapOf("errors" to errors),
        )
    }
}

/** Routes of the deletion impact and of the deletion of NPCs, PCs, organizations and locations (FR-011 to FR-015). */
@Suppress("LongMethod")
fun Route.deletionRoutes(gateway: CampaignGateway) {
    /*
     * What deleting an NPC takes with it: its links by kind, the texts that mention it. Changes nothing.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 200 application/json [DeletionImpactDto] The counts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    get("/api/campaigns/{campaignId}/npcs/{npcId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        call.respond(
            gateway.inCampaign(id) { it.withFreeRelations(it.npcs.deletionImpact(npcId).toDto(), listOf(npcId)) },
        )
    }

    /*
     * Delete an NPC, its links and highlights and its search document; the texts that mention it keep its last name
     * as plain text, without changing their order.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 204 The NPC is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or NPC.
     */
    delete("/api/campaigns/{campaignId}/npcs/{npcId}") {
        val id = call.campaignIdOrNotFound()
        val npcId = call.npcIdOrNotFound()
        gateway.inCampaign(id) { it.npcs.delete(npcId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * What deleting a player character takes with it: its links by kind (with its highlights), the texts that
     * mention it. Changes nothing.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 200 application/json [DeletionImpactDto] The counts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    get("/api/campaigns/{campaignId}/player-characters/{pcId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        call.respond(
            gateway.inCampaign(
                id,
            ) { it.withFreeRelations(it.playerCharacters.deletionImpact(pcId).toDto(), listOf(pcId)) },
        )
    }

    /*
     * Delete a player character, its links and highlights and its search document; the texts that mention it keep
     * its last name as plain text.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 204 The PC is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or PC.
     */
    delete("/api/campaigns/{campaignId}/player-characters/{pcId}") {
        val id = call.campaignIdOrNotFound()
        val pcId = call.pcIdOrNotFound()
        gateway.inCampaign(id) { it.playerCharacters.delete(pcId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * What deleting an organization takes with it: its members, where it operates, the texts that mention it.
     * Changes nothing.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 200 application/json [DeletionImpactDto] The counts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or organization.
     */
    get("/api/campaigns/{campaignId}/organizations/{organizationId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        call.respond(
            gateway.inCampaign(id) {
                it.withFreeRelations(it.organizations.deletionImpact(organizationId).toDto(), listOf(organizationId))
            },
        )
    }

    /*
     * Delete an organization, its links and its search document; the search documents of its members are rebuilt
     * and the texts that mention it keep its last name as plain text.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 204 The organization is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or organization.
     */
    delete("/api/campaigns/{campaignId}/organizations/{organizationId}") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        gateway.inCampaign(id) { it.organizations.delete(organizationId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * What deleting a world concept takes with it: the information items about it (`links.about`), its free
     * relations, the texts that mention it and the copies of its block that PCs keep. Changes nothing.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 200 application/json [WorldConceptImpactDto] The counts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or concept.
     */
    get("/api/campaigns/{campaignId}/concepts/{conceptId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val conceptId = call.conceptIdOrNotFound()
        call.respond(
            gateway.inCampaign(id) {
                val impact = it.concepts.deletionImpact(conceptId)
                WorldConceptImpactDto(
                    impact.name,
                    impact.ties.mentionedIn,
                    it.freeRelations.count(listOf(conceptId)),
                    impact.ties.informationItems,
                    impact.copiesKept,
                )
            },
        )
    }

    /*
     * Delete a world concept, its block, its links and its search document; the texts that mention it keep its last
     * name as plain text, the information items about it stay and the PCs keep their copies of its block.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 204 The concept is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or concept.
     */
    delete("/api/campaigns/{campaignId}/concepts/{conceptId}") {
        val id = call.campaignIdOrNotFound()
        val conceptId = call.conceptIdOrNotFound()
        gateway.inCampaign(id) { it.concepts.delete(conceptId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * What deleting an object takes with it: the information items about it (`links.about`), its free
     * relations and the texts that mention it. Changes nothing.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 200 application/json [ItemDeletionImpactDto] The counts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or object.
     */
    get("/api/campaigns/{campaignId}/items/{itemId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        call.respond(
            gateway.inCampaign(id) {
                val impact = it.items.deletionImpact(itemId)
                ItemDeletionImpactDto(
                    impact.name,
                    impact.ties.mentionedIn,
                    it.freeRelations.count(listOf(itemId)),
                    impact.ties.informationItems,
                    impact.ties.holders,
                    impact.ties.locations,
                )
            },
        )
    }

    /*
     * Delete an object, its links and its search document; the texts that mention it keep its last
     * name as plain text and the information items about it stay.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 204 The object is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or object.
     */
    delete("/api/campaigns/{campaignId}/items/{itemId}") {
        val id = call.campaignIdOrNotFound()
        val itemId = call.itemIdOrNotFound()
        gateway.inCampaign(id) { it.items.delete(itemId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * What deleting a class or trade takes with it: the characters that have it (`links.roles`), its specialization
     * links (`links.specializations`), the texts that mention it and the copies of its block that PCs keep, and the
     * information items about it, which stay (`links.informationItems`). Changes nothing.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 200 application/json [DeletionImpactDto] The counts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or class.
     */
    get("/api/campaigns/{campaignId}/character-classes/{classId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        call.respond(
            gateway.inCampaign(id) {
                it.withFreeRelations(it.characterClasses.deletionImpact(classId).toDto(), listOf(classId))
            },
        )
    }

    /*
     * Delete a class or trade, its block, its role, "Sobre" and specialization links and its search document; the
     * texts that mention it keep its last name as plain text, the PCs keep their copies of its block and the
     * information items about it stay.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 204 The class is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or class.
     */
    delete("/api/campaigns/{campaignId}/character-classes/{classId}") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        gateway.inCampaign(id) { it.characterClasses.delete(classId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * What deleting an information item takes with it: the entities it is about and the texts that mention it.
     * Changes nothing.
     *
     * Tag: Deletion
     *
     * Responses:
     *  - 200 application/json [DeletionImpactDto] The counts.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or item.
     */
    get("/api/campaigns/{campaignId}/information/{infoId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val infoId = call.infoIdOrNotFound()
        call.respond(
            gateway.inCampaign(
                id,
            ) { it.withFreeRelations(it.information.deletionImpact(infoId).toDto(), listOf(infoId)) },
        )
    }

    /*
     * What deleting a location takes with it. With `contained=delete` the counts also cover every location inside
     * it; with `moveUp` (the default) they cover the location alone. `contained` of the answer is the number of
     * locations inside it, at every level. Changes nothing.
     *
     * Tag: Deletion
     *
     * Parameters:
     *  - contained [query] `delete` or `moveUp`.
     *
     * Responses:
     *  - 200 application/json [DeletionImpactDto] The counts.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: `contained` is not `delete` or `moveUp`.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     */
    get("/api/campaigns/{campaignId}/locations/{locationId}/deletion-impact") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val contained = call.containedParameter()
        call.respond(
            gateway.inCampaign(id) {
                val impact = it.locations.deletionImpact(locationId, contained).toDto()
                val inside =
                    if (contained ==
                        ContainedMode.DELETE
                    ) {
                        it.locations.descendantsOf(locationId).map { ref -> ref.id }
                    } else {
                        emptyList()
                    }
                it.withFreeRelations(impact, listOf(locationId) + inside)
            },
        )
    }

    /*
     * Delete a location, its links and its search document; the search documents of the NPCs that frequented it
     * are rebuilt and the texts that mention it keep its last name as plain text. `contained` is required when it
     * has locations inside: `moveUp` moves them to its parent (the root if it has none), `delete` deletes them too.
     *
     * Tag: Deletion
     *
     * Parameters:
     *  - contained [query] `delete` or `moveUp`.
     *
     * Responses:
     *  - 204 The location is deleted.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: `contained` is missing although it
     *    has locations inside, or is not `delete` or `moveUp`; nothing changes.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     */
    delete("/api/campaigns/{campaignId}/locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val contained = call.containedParameter()
        gateway.inCampaign(id) { it.locations.delete(locationId, contained) }
        call.respond(HttpStatusCode.NoContent)
    }
}
