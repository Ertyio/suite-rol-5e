// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.features.locations.application.DuplicateLocationName
import io.github.ertyio.suiterol.features.locations.application.LocationChanges
import io.github.ertyio.suiterol.features.locations.application.LocationCycle
import io.github.ertyio.suiterol.features.locations.application.LocationDetails
import io.github.ertyio.suiterol.features.locations.application.LocationNotFound
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.locations.domain.LocationNode
import io.github.ertyio.suiterol.features.locations.domain.LocationRef
import io.github.ertyio.suiterol.features.locations.domain.locationOrder
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlin.uuid.Uuid

/** A reference to an entity (id, name, disambiguator): path and children of a location, `duplicate-name` problems. */
@Serializable
data class EntityRefDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** The image of the portrait of an NPC or a PC; absent when there is none or the entity is of another type. */
    val portraitImageId: String? = null,
)

/** A node of the location tree. */
@Serializable
data class LocationNodeDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** The directly contained locations, ordered alphabetically ignoring case and accents. */
    val children: List<LocationNodeDto>,
)

/** A location with its path and contained locations. */
@Serializable
data class LocationDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    /** The secret part, stored apart from the description; at most 10,000 characters. */
    val secret: String? = null,
    /** Type tags, trimmed and without repeats. */
    val types: List<String>,
    /** The location it is inside; absent at the root. */
    val parentId: String? = null,
    /** From the root to the location itself, which is the last element. */
    val path: List<EntityRefDto>,
    /** The directly contained locations, ordered alphabetically. */
    val children: List<EntityRefDto>,
)

/** Body of `POST /api/campaigns/{campaignId}/locations`. */
@Serializable
data class CreateLocationRequest(
    /** Required, at most 120 characters. */
    val name: String = "",
    /** Optional, 1 to 60 characters; tells apart locations with the same name. */
    val disambiguator: String? = null,
    /** Optional, at most 10,000 characters. */
    val description: String? = null,
    /** Optional type tags of at most 40 characters each. */
    val types: List<String>? = null,
    /** Optional id of the location this one is inside. */
    val parentId: String? = null,
)

/** Problem `duplicate-name` (409): the locations that already have the name. */
@Serializable
data class DuplicateNameProblem(
    val type: String,
    val title: String,
    val status: Int,
    val matches: List<EntityRefDto>,
)

private fun LocationRef.toDto() = EntityRefDto(id.toString(), name, disambiguator)

private fun LocationNode.flattened(): List<LocationRef> = listOf(ref) + children.flatMap { it.flattened() }

private fun LocationNode.toDto(): LocationNodeDto =
    LocationNodeDto(ref.id.toString(), ref.name, ref.disambiguator, children.map { it.toDto() })

private fun LocationDetails.toDto() =
    LocationDto(
        id = location.id.toString(),
        name = location.name,
        disambiguator = location.disambiguator,
        description = location.description,
        secret = location.secret,
        types = location.types,
        parentId = location.parentId?.toString(),
        path = path.map { it.toDto() },
        children = children.map { it.toDto() },
    )

private suspend inline fun <reified T : Any> ApplicationCall.receiveLocationBody(): T =
    try {
        receive<T>()
    } catch (_: Exception) {
        throw MalformedBody()
    }

/** The `{locationId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.locationIdOrNotFound(): Uuid =
    parameters["locationId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("locationId")

/** Maps the errors of the locations to problems (FR-009, FR-013, FR-019); called by [installProblemDetails]. */
internal fun StatusPagesConfig.locationProblems() {
    exception<LocationNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<LocationCycle> { call, _ ->
        call.respondProblem(ProblemSlug.LOCATION_CYCLE, HttpStatusCode.Conflict)
    }
    exception<DuplicateLocationName> { call, cause ->
        val matches: JsonElement =
            buildJsonArray {
                cause.matches.forEach {
                    add(
                        buildJsonObject {
                            put("id", JsonPrimitive(it.id.toString()))
                            put("name", JsonPrimitive(it.name))
                            it.disambiguator?.let { text -> put("disambiguator", JsonPrimitive(text)) }
                        },
                    )
                }
            }
        call.respondProblem(ProblemSlug.DUPLICATE_NAME, HttpStatusCode.Conflict, extra = mapOf("matches" to matches))
    }
}

/** Routes of the locations of a campaign (FR-013 to FR-020). Business errors are mapped by [installProblemDetails]. */
fun Route.locationRoutes(gateway: CampaignGateway) {
    /*
     * The locations as a tree: every location at the root has its contained locations in `children`, recursively;
     * each level is ordered alphabetically ignoring case and accents. With `value`, the locations that have any of
     * those types come as a flat list in the same shape: each one at the root, with no `children`, ordered
     * alphabetically.
     *
     * Tag: Locations
     *
     * Parameters:
     *  - value [query] A type to keep; repeat it for several: the locations that have any of them, ignoring case
     *    and accents. Absent returns the tree.
     *
     * Responses:
     *  - 200 application/json The root locations with their contained ones.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/locations") {
        val id = call.campaignIdOrNotFound()
        val values = call.valueParameters()
        call.respond(
            gateway.inCampaign(id) { services ->
                val tree = services.locations.tree()
                if (values == null) {
                    tree.map { node -> node.toDto() }
                } else {
                    val kept = services.listFilters.locations.idsWith(values)
                    tree
                        .flatMap { it.flattened() }
                        .filter { it.id in kept }
                        .sortedWith(locationOrder)
                        .map { ref -> LocationNode(ref, emptyList()).toDto() }
                }
            },
        )
    }

    /*
     * Create a location, at the root or inside `parentId`. A name equal (ignoring case, accents and extra spaces)
     * to another location's is refused unless a disambiguator that is not yet used with that name is given.
     *
     * Tag: Locations
     *
     * Responses:
     *  - 201 application/json [LocationDto] The created location.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or parent.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/locations") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveLocationBody<CreateLocationRequest>()
        val new =
            NewLocation(
                body.name,
                body.disambiguator,
                body.description,
                body.types.orEmpty(),
                body.parentId?.toUuidOrMalformed(),
            )
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.locations.create(new) }.toDto())
    }

    /*
     * Get a location with its path from the root and its directly contained locations.
     *
     * Tag: Locations
     *
     * Responses:
     *  - 200 application/json [LocationDto] The location.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or location.
     */
    get("/api/campaigns/{campaignId}/locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.locations.get(locationId) }.toDto())
    }

    /*
     * Change a location. The body is a JSON object with optional `name`, `disambiguator`, `description`, `secret`,
     * `types` and `parentId`: an absent member is unchanged and `null` clears it; `parentId: null` moves the
     * location (with its contained locations) to the root.
     *
     * Tag: Locations
     *
     * Responses:
     *  - 200 application/json [LocationDto] The updated location.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign, location or parent.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`, or `location-cycle` (no `matches`).
     */
    patch("/api/campaigns/{campaignId}/locations/{locationId}") {
        val id = call.campaignIdOrNotFound()
        val locationId = call.locationIdOrNotFound()
        val changes = call.receiveLocationBody<JsonObject>().toChanges()
        call.respond(gateway.inCampaign(id) { it.locations.update(locationId, changes) }.toDto())
    }

    /*
     * Type tags already used in the campaign that start with `prefix` (ignoring case and accents), sorted,
     * at most 20.
     *
     * Tag: Locations
     *
     * Parameters:
     *  - prefix [query] The typed text; empty or absent suggests the first tags.
     *
     * Responses:
     *  - 200 application/json The tags.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/location-types") {
        val id = call.campaignIdOrNotFound()
        val prefix = call.request.queryParameters["prefix"].orEmpty()
        call.respond(gateway.inCampaign(id) { it.locations.typeSuggestions(prefix) })
    }
}
