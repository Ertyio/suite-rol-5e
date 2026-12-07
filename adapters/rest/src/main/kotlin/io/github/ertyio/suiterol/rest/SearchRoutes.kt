// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.search.application.EntityResult
import io.github.ertyio.suiterol.features.search.application.MAX_RESULTS
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/** A piece of a matched text; the highlighted ones are the match. */
@Serializable
data class FragmentPartDto(
    val text: String,
    val highlighted: Boolean,
)

/** One search result. */
@Serializable
data class SearchResultDto(
    /** `NPC`, `PC`, `LOCATION`, `ORGANIZATION`, `INFORMATION` or `CHARACTER_CLASS`. */
    val type: String,
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** Field of the match (`description`, `motivations`, `tags`, `locations`, `secret`…), absent for a name match. */
    val matchedField: String? = null,
    /** Up to 120 characters of the matched field, absent when the name matched. */
    val fragment: List<FragmentPartDto>? = null,
    /** True when the entity was found only through approximate matching. */
    val approximate: Boolean,
    /** Information items only: not yet canon. False for every other type. */
    val draft: Boolean,
    /** Information items only: a belief that may be false. False for every other type. */
    val rumor: Boolean,
)

/** Body of `GET /api/campaigns/{campaignId}/search`. */
@Serializable
data class SearchResponse(
    val results: List<SearchResultDto>,
)

private fun EntityResult.toDto() =
    SearchResultDto(
        type =
            when (ref.type) {
                EntityType.NPC -> "NPC"
                EntityType.LOCATION -> "LOCATION"
                EntityType.PC -> "PC"
                EntityType.ORGANIZATION -> "ORGANIZATION"
                EntityType.INFORMATION -> "INFORMATION"
                EntityType.CHARACTER_CLASS -> "CHARACTER_CLASS"
            },
        id = ref.id.toString(),
        name = name,
        disambiguator = disambiguator,
        matchedField = matchedField,
        fragment = fragment?.map { FragmentPartDto(it.text, it.highlighted) },
        approximate = approximate,
        draft = draft,
        rumor = rumor,
    )

private fun ApplicationCall.typesParameter(): Set<EntityType> =
    request.queryParameters
        .getAll("type")
        .orEmpty()
        .map { name -> EntityType.entries.firstOrNull { it.name == name } ?: throw MalformedBody() }
        .toSet()

/** `match=names` (true) or `all` (false, the default); anything else is a 400. */
private fun ApplicationCall.matchParameter(): Boolean =
    when (request.queryParameters["match"]) {
        null, "all" -> false
        "names" -> true
        else -> throw MalformedBody()
    }

private fun ApplicationCall.excludeParameter(): Uuid? =
    request.queryParameters["exclude"]?.let { runCatching { Uuid.parse(it) }.getOrNull() ?: throw MalformedBody() }

private fun ApplicationCall.limitParameter(): Int =
    request.queryParameters["limit"]?.let { text ->
        text.toIntOrNull()?.takeIf { it in 1..MAX_RESULTS } ?: throw MalformedBody()
    } ?: MAX_RESULTS

/** Routes of the direct search (FR-024, FR-025, FR-029). */
fun Route.searchRoutes(gateway: CampaignGateway) {
    /*
     * Search the entities of a campaign: every searched word must match the beginning of a word of
     * the name, disambiguator, description, motivations, tags or secret part, ignoring case and accents. Name
     * matches come first, then text matches, then approximate ones (words of 4 or more characters with a
     * typo). An empty `q` returns no results. At most 50 results.
     *
     * Tag: Search
     *
     * Parameters:
     *  - q [query] The text to search.
     *  - type [query] Entity type to keep (`NPC`, `PC`, `LOCATION`, `ORGANIZATION`, `INFORMATION`,
     *    `CHARACTER_CLASS`); repeat it for several, absent keeps every type. The filter applies before the limit.
     *  - match [query] `all` (the default) or `names`: with `names` only the entities whose name or disambiguator
     *    match are returned, which is what the mention suggestions use. An information item without a title has no
     *    name, so it is never returned then.
     *  - exclude [query] The id of an entity to leave out of the results.
     *  - limit [query] Maximum number of results, from 1 to 50 (the default).
     *
     * Responses:
     *  - 200 application/json [SearchResponse] The results.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a `type`, `match`, `exclude` or
     *    `limit` is not valid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/search") {
        val id = call.campaignIdOrNotFound()
        val query = call.request.queryParameters["q"].orEmpty()
        val types = call.typesParameter()
        val namesOnly = call.matchParameter()
        val exclude = call.excludeParameter()
        val limit = call.limitParameter()
        val results = gateway.inCampaign(id) { it.search(query, types, limit, namesOnly, exclude) }
        // Relation results reach the route in T03 of spec 010; until then they are dropped.
        call.respond(SearchResponse(results.filterIsInstance<EntityResult>().map { it.toDto() }))
    }
}
