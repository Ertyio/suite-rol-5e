// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.search.application.ClassificationValues
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/** What the labels of a filter are: the free types ("Tipo") or the roles ("Rol"). */
@Serializable
enum class ClassificationKindDto { TYPE, ROLE }

/** One value of a filter and how many entities have it. */
@Serializable
data class FilterValueDto(
    val value: String,
    val count: Int,
)

/** Body of `GET /api/campaigns/{campaignId}/classification-values`. */
@Serializable
data class ClassificationValuesDto(
    val kind: ClassificationKindDto,
    val values: List<FilterValueDto>,
)

private fun ClassificationValues.toDto() =
    ClassificationValuesDto(
        kind =
            when (kind) {
                ClassificationKind.TYPE -> ClassificationKindDto.TYPE
                ClassificationKind.ROLE -> ClassificationKindDto.ROLE
            },
        values = values.map { FilterValueDto(it.value, it.count) },
    )

/** The repeatable `value` query parameter: null when absent (no filter), else the chosen values (spec 017). */
internal fun ApplicationCall.valueParameters(): Set<String>? =
    request.queryParameters
        .getAll("value")
        ?.toSet()

/** Keeps the [items] whose id is among those of [filter] for [values]; all of them when [values] is null. */
internal fun <T> List<T>.classifiedBy(
    filter: ListFilter,
    values: Set<String>?,
    id: (T) -> Uuid,
): List<T> {
    if (values == null) return this
    val kept = filter.idsWith(values)
    return filter { id(it) in kept }
}

/** Routes of the values of the "Tipo" and "Rol" filters (spec 017 FR-019, FR-020). */
fun Route.classificationRoutes(gateway: CampaignGateway) {
    /*
     * The values of the filter of one entity type, in alphabetical order, each with the number of entities that
     * have it. Values that differ only in case or accents are one, shown as written in the oldest entity that has
     * it. `TYPE` are the free types of locations, organizations, concepts and objects; `ROLE` are the roles of NPCs
     * and PCs together with the names of their classes or trades (not those of the classes they specialize).
     *
     * Tag: Search
     *
     * Parameters:
     *  - type [query] The name of an `EntityType` that has types or roles.
     *
     * Responses:
     *  - 200 application/json [ClassificationValuesDto] The kind and the values.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the `type` is missing, unknown or
     *    has no types or roles.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/classification-values") {
        val id = call.campaignIdOrNotFound()
        val name = call.request.queryParameters["type"]
        val type = EntityType.entries.firstOrNull { it.name == name } ?: throw InvalidQuery("type")
        val values = gateway.inCampaign(id) { it.filterValues(type) } ?: throw InvalidQuery("type")
        call.respond(values.toDto())
    }
}
