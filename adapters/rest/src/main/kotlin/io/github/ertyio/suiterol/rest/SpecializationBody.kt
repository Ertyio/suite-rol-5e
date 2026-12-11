// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.features.links.application.ClassLineageView
import io.github.ertyio.suiterol.features.links.application.SpecializationCycle
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlin.uuid.Uuid

/** A class a specialization names: its id and name. */
@Serializable
data class ClassNameDto(
    val id: String,
    val name: String,
)

/** The place of a class among the specializations (spec 014 FR-016, FR-017). */
@Serializable
data class ClassLineageDto(
    /** The classes this one is a direct specialization of, alphabetically ignoring case and accents. */
    val parents: List<ClassNameDto>,
    /** The classes that are direct specializations of this one, alphabetically ignoring case and accents. */
    val specializations: List<ClassNameDto>,
    /** Every class this one is, directly or through others, a specialization of: it cannot become its child. */
    val ancestorIds: List<String>,
    /** Every class that is, directly or through others, a specialization of this one: it cannot become its parent. */
    val descendantIds: List<String>,
)

/** Problem `specialization-cycle` (409): the classes of the cycle, in order, the first one repeated at the end. */
@Serializable
data class SpecializationCycleProblem(
    val type: String,
    val title: String,
    val status: Int,
    val cycle: List<ClassNameDto>,
)

private fun EntitySummary.toClassNameDto() = ClassNameDto(ref.id.toString(), name)

internal fun ClassLineageView.toDto() =
    ClassLineageDto(
        parents.map { it.toClassNameDto() },
        specializations.map { it.toClassNameDto() },
        ancestorIds.map { it.toString() },
        descendantIds.map { it.toString() },
    )

/** The `{parentId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.parentIdOrNotFound(): Uuid =
    parameters["parentId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("parentId")

/** Maps the errors of the specializations to problems; called by `characterClassProblems`. */
internal fun StatusPagesConfig.specializationProblems() {
    exception<SpecializationCycle> { call, cause ->
        val cycle: JsonElement =
            buildJsonArray {
                cause.path.forEach {
                    add(
                        buildJsonObject {
                            put("id", JsonPrimitive(it.ref.id.toString()))
                            put("name", JsonPrimitive(it.name))
                        },
                    )
                }
            }
        call.respondProblem(ProblemSlug.SPECIALIZATION_CYCLE, HttpStatusCode.Conflict, extra = mapOf("cycle" to cycle))
    }
}

/** Routes of the specializations of the classes (spec 014 FR-016, FR-017). */
internal fun Route.specializationRoutes(gateway: CampaignGateway) {
    /*
     * Say that a class or trade is a specialization of another (the parent). Doing it again changes nothing; a class
     * may have several parents. Nothing is inherited.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 204 The class is a specialization of the parent.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, class or parent.
     *  - 409 application/problem+json [SpecializationCycleProblem] `specialization-cycle`: the class would be a
     *    specialization of itself or the parent already is one of it, directly or through others; `cycle` names the
     *    classes in order.
     */
    put("/api/campaigns/{campaignId}/character-classes/{classId}/parents/{parentId}") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        val parentId = call.parentIdOrNotFound()
        gateway.inCampaign(id) { it.links.addSpecialization(classId, parentId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * Say that a class or trade is no longer a specialization of another.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 204 The class is no longer a specialization of the parent.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or no such specialization.
     */
    delete("/api/campaigns/{campaignId}/character-classes/{classId}/parents/{parentId}") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        val parentId = call.parentIdOrNotFound()
        gateway.inCampaign(id) { it.links.removeSpecialization(classId, parentId) }
        call.respond(HttpStatusCode.NoContent)
    }

    /*
     * The parents and the specializations of a class or trade, and the ids of all its ancestors and descendants, from
     * which a selector can disable the classes that would close a cycle.
     *
     * Tag: Character classes
     *
     * Responses:
     *  - 200 application/json [ClassLineageDto] The lineage.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or class.
     */
    get("/api/campaigns/{campaignId}/character-classes/{classId}/specializations") {
        val id = call.campaignIdOrNotFound()
        val classId = call.classIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.links.classLineage(classId) }.toDto())
    }
}
