// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.search.application.SearchResult
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.serialization.Serializable

/** A piece of a matched text; the highlighted ones are the match. */
@Serializable
data class FragmentPartDto(
    val text: String,
    val highlighted: Boolean,
)

/** One search result. */
@Serializable
data class SearchResultDto(
    /** `NPC`, `PC`, `LOCATION`, `ORGANIZATION` or `INFORMATION`. */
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

private fun SearchResult.toDto() =
    SearchResultDto(
        type =
            when (ref.type) {
                EntityType.NPC -> "NPC"
                EntityType.LOCATION -> "LOCATION"
                EntityType.PC -> "PC"
                EntityType.ORGANIZATION -> "ORGANIZATION"
                EntityType.INFORMATION -> "INFORMATION"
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
     *  - type [query] Entity type to keep (`NPC`, `PC`, `LOCATION`, `ORGANIZATION`, `INFORMATION`); repeat it for
     *    several, absent keeps every type. The filter applies before the limit of 50 results.
     *
     * Responses:
     *  - 200 application/json [SearchResponse] The results.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a `type` is not valid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/search") {
        val id = call.campaignIdOrNotFound()
        val query = call.request.queryParameters["q"].orEmpty()
        val types =
            call.request.queryParameters
                .getAll("type")
                .orEmpty()
                .map { name -> EntityType.entries.firstOrNull { it.name == name } ?: throw MalformedBody() }
                .toSet()
        val results = gateway.inCampaign(id) { it.search(query, types) }
        call.respond(SearchResponse(results.map { it.toDto() }))
    }
}
