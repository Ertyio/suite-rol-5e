// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.domain.RelationRow
import io.github.ertyio.suiterol.features.search.application.EntityResult
import io.github.ertyio.suiterol.features.search.application.MAX_RESULTS
import io.github.ertyio.suiterol.features.search.application.RelationResult
import io.github.ertyio.suiterol.features.search.application.SearchResult
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.uuid.Uuid

/** A piece of a matched text; the highlighted ones are the match. */
@Serializable
data class FragmentPartDto(
    val text: String,
    val highlighted: Boolean,
)

/** The names a search result `type` takes: every entity type, and `RELATION`. */
private val searchResultTypes: List<String> = EntityType.entries.map { it.name } + RELATION_TYPE

/** Serializes the `type` of a result as a string, declared in the contract as an enumeration of [searchResultTypes]. */
@OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
internal object SearchResultTypeSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        buildSerialDescriptor("SearchResultType", SerialKind.ENUM) {
            searchResultTypes.forEach {
                element(
                    it,
                    PrimitiveSerialDescriptor("SearchResultType.$it", PrimitiveKind.STRING),
                )
            }
        }

    override fun serialize(
        encoder: Encoder,
        value: String,
    ) = encoder.encodeEnum(descriptor, searchResultTypes.indexOf(value))

    override fun deserialize(decoder: Decoder): String = searchResultTypes[decoder.decodeEnum(descriptor)]
}

/** One search result. */
@Serializable
data class SearchResultDto(
    /** The name of an `EntityType`, or `RELATION`. */
    @Serializable(with = SearchResultTypeSerializer::class)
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
    /** Information items and relations only: not yet canon. False for every other type. */
    val draft: Boolean,
    /** Information items only: a belief that may be false. False for every other type. */
    val rumor: Boolean,
    /** Relations only (`type` is `RELATION`): the relation behind the result. */
    val relation: RelationResultDto? = null,
    /** The alias that matched, as plain text, absent when the match is not an alias (spec 017 FR-004). */
    val alias: String? = null,
)

/**
 * The relation of a `RELATION` result. [from] and [to] follow the reading that matched: [label] is that reading and
 * [from] the end it is read from. [freeRelationId] is absent for a typed link, which is [typed] alone.
 */
@Serializable
data class RelationResultDto(
    val from: RelationEndDto,
    val to: RelationEndDto,
    val label: String,
    val freeRelationId: String? = null,
    /** The typed links of the pair of a free relation, or the typed link itself. */
    val typed: List<TypedRelationDto>,
)

/** Body of `GET /api/campaigns/{campaignId}/search`. */
@Serializable
data class SearchResponse(
    val results: List<SearchResultDto>,
)

private fun EntityResult.toDto() =
    SearchResultDto(
        type = ref.type.name,
        id = ref.id.toString(),
        name = name,
        disambiguator = disambiguator,
        matchedField = matchedField,
        fragment = fragment?.map { FragmentPartDto(it.text, it.highlighted) },
        approximate = approximate,
        draft = draft,
        rumor = rumor,
        alias = alias,
    )

/** The relation of a result, read from the end that matched (spec 010 FR-011); null when it no longer exists. */
private fun RelationResult.toDto(row: RelationRow?): SearchResultDto? {
    row ?: return null
    val free = row.relation
    val label =
        if (free != null) {
            if (fromTarget) free.inverseLabel ?: free.label else free.label
        } else {
            row.typed
                .first()
                .kind
                .reading(!fromTarget)
        }
    val from = if (fromTarget) row.target else row.source
    val to = if (fromTarget) row.source else row.target
    return SearchResultDto(
        type = RELATION_TYPE,
        id = key,
        name = label,
        fragment = fragment.map { FragmentPartDto(it.text, it.highlighted) },
        approximate = false,
        draft = free?.draft ?: false,
        rumor = false,
        relation =
            RelationResultDto(
                from = from.toEndDto(),
                to = to.toEndDto(),
                label = label,
                freeRelationId = free?.id?.toString(),
                typed = row.typed.map { it.toDto(row) },
            ),
    )
}

private fun List<SearchResult>.toDtos(rows: Map<String, RelationRow>): List<SearchResultDto> =
    mapNotNull {
        when (it) {
            is EntityResult -> it.toDto()
            is RelationResult -> it.toDto(rows[it.key])
        }
    }

/** The `type` values: entity types, and `RELATION` for the relations (spec 010 FR-011). */
private const val RELATION_TYPE = "RELATION"

private class TypeFilter(
    val entityTypes: Set<EntityType>,
    val entities: Boolean,
    val relations: Boolean,
)

/** No `type`: entities and relations. Types without `RELATION`: entities only. `RELATION` alone: relations only. */
private fun ApplicationCall.typesParameter(): TypeFilter {
    val names = request.queryParameters.getAll("type").orEmpty()
    val entityTypes =
        names
            .filter { it != RELATION_TYPE }
            .map { name -> EntityType.entries.firstOrNull { it.name == name } ?: throw MalformedBody() }
            .toSet()
    val relation = RELATION_TYPE in names
    return TypeFilter(
        entityTypes,
        entities = names.isEmpty() || entityTypes.isNotEmpty(),
        relations =
            names.isEmpty() || relation,
    )
}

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

/** The ids of the one entity type of [types] that have any of [values]; `value` is invalid in any other case. */
private fun CampaignServices.onlyClassified(
    types: TypeFilter,
    values: Set<String>,
): Set<Uuid> {
    val type = types.entityTypes.singleOrNull()?.takeIf { !types.relations } ?: throw InvalidQuery("value")
    return classifiedIds(type, values) ?: throw InvalidQuery("value")
}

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
     *  - type [query] Type to keep (the name of an `EntityType`, or `RELATION` for the free relations and typed
     *    links, found by their readings and the names of their ends); repeat it for several, absent keeps every
     *    type, relations included. The filter applies before the limit.
     *  - match [query] `all` (the default) or `names`: with `names` only the entities whose name or disambiguator
     *    match are returned, which is what the mention suggestions use. An information item without a title has no
     *    name, so it is never returned then.
     *  - exclude [query] The id of an entity to leave out of the results.
     *  - limit [query] Maximum number of results, from 1 to 50 (the default).
     *  - value [query] A type or role to keep, only with one entity `type` that has types or roles (see
     *    `classification-values`); repeat it for several: the entities that have any of them, ignoring case and
     *    accents. The filter applies before the limit.
     *
     * Responses:
     *  - 200 application/json [SearchResponse] The results.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a `type`, `match`, `exclude`,
     *    `limit` or `value` is not valid (`value` needs exactly one entity `type` that has types or roles).
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/search") {
        val id = call.campaignIdOrNotFound()
        val query = call.request.queryParameters["q"].orEmpty()
        val types = call.typesParameter()
        val namesOnly = call.matchParameter()
        val exclude = call.excludeParameter()
        val limit = call.limitParameter()
        val values = call.valueParameters()
        val results =
            gateway.inCampaign(id) { services ->
                val only = values?.let { services.onlyClassified(types, it) }
                val found =
                    services.search(
                        query,
                        types.entityTypes,
                        limit,
                        namesOnly,
                        exclude,
                        relations = types.relations,
                        entities = types.entities,
                        only = only,
                    )
                val keys = found.filterIsInstance<RelationResult>().map { it.key }
                found.toDtos(if (keys.isEmpty()) emptyMap() else services.freeRelations.relationsByKey(keys))
            }
        call.respond(SearchResponse(results))
    }
}
