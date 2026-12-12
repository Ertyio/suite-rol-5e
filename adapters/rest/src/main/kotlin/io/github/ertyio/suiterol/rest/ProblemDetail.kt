// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.CampaignNameTaken
import io.github.ertyio.suiterol.core.campaign.application.CampaignNewerVersion
import io.github.ertyio.suiterol.core.campaign.application.CampaignNotFound
import io.github.ertyio.suiterol.core.campaign.application.DeletionNotConfirmed
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.request.path
import io.ktor.server.response.respondText
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/** RFC 9457 Problem Details body. Specific problems add members (`errors`, `matches`), see [respondProblem]. */
@Serializable
data class ProblemDetail(
    val type: String,
    val title: String,
    val status: Int,
    val detail: String? = null,
)

val ProblemJson: ContentType = ContentType("application", "problem+json")

private val json = Json { explicitNulls = false }

private const val API_PREFIX = "/api"

internal fun isApiPath(path: String): Boolean = path == API_PREFIX || path.startsWith("$API_PREFIX/")

/**
 * Answers errors under `/api` as `application/problem+json` (FR-006, ADR-0009):
 * unknown paths give 404 `about:blank` / `Not Found`; unhandled exceptions give 500.
 */
fun Application.installProblemDetails() {
    install(StatusPages) {
        status(HttpStatusCode.NotFound, HttpStatusCode.MethodNotAllowed) { call, status ->
            if (isApiPath(call.request.path())) {
                call.respondProblem(status)
            }
        }
        exception<InvalidFields> { call, cause ->
            val errors =
                buildJsonArray {
                    cause.errors.forEach {
                        add(
                            buildJsonObject {
                                put("field", JsonPrimitive(it.field))
                                put("code", JsonPrimitive(it.code.code))
                            },
                        )
                    }
                }
            call.respondValidationFailed(errors)
        }
        exception<CampaignNotFound> { call, _ ->
            call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
        }
        exception<MalformedPathId> { call, _ ->
            call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
        }
        exception<CampaignNameTaken> { call, _ ->
            call.respondProblem(ProblemSlug.CAMPAIGN_NAME_TAKEN, HttpStatusCode.Conflict)
        }
        exception<CampaignNewerVersion> { call, _ ->
            call.respondProblem(ProblemSlug.CAMPAIGN_NEWER_VERSION, HttpStatusCode.Conflict)
        }
        exception<DeletionNotConfirmed> { call, _ ->
            call.respondProblem(ProblemSlug.DELETION_NOT_CONFIRMED, HttpStatusCode.BadRequest)
        }
        locationProblems()
        deletionProblems()
        npcProblems()
        linkProblems()
        pcProblems()
        organizationProblems()
        textEntityProblems()
        queryProblems()
        informationProblems()
        characterClassProblems()
        knowledgeProblems()
        freeRelationProblems()
        imageProblems()
        portabilityProblems()
        exception<Throwable> { call, cause ->
            call.application.environment.log
                .error("Unhandled exception", cause)
            call.respondProblem(HttpStatusCode.InternalServerError)
        }
    }
}

/** A body that is not a JSON object, or a query parameter that is not valid, is a `validation-failed`. */
private fun StatusPagesConfig.queryProblems() {
    exception<MalformedBody> { call, _ ->
        call.respondValidationFailed(buildJsonArray { })
    }
    exception<InvalidQuery> { call, cause ->
        call.respondValidationFailed(
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("field", JsonPrimitive(cause.parameter))
                        put("code", JsonPrimitive("invalid"))
                    },
                )
            },
        )
    }
}

/** The problems of the entities that have a name, free types and long texts only: concepts and objects. */
private fun StatusPagesConfig.textEntityProblems() {
    conceptProblems()
    itemProblems()
}

/** Slugs of the problems of plan 004 section 2.6; the `type` is `urn:suite-rol-5e:problem:<slug>`. */
object ProblemSlug {
    const val VALIDATION_FAILED = "validation-failed"
    const val DUPLICATE_NAME = "duplicate-name"
    const val CAMPAIGN_NAME_TAKEN = "campaign-name-taken"
    const val CAMPAIGN_NEWER_VERSION = "campaign-newer-version"
    const val LOCATION_CYCLE = "location-cycle"
    const val SPECIALIZATION_CYCLE = "specialization-cycle"
    const val DELETION_NOT_CONFIRMED = "deletion-not-confirmed"
    const val NOT_FOUND = "not-found"
    const val NO_COMMON_KNOWLEDGE = "no-common-knowledge"
    const val SAME_ENTITY = "same-entity"
    const val DUPLICATE_RELATION = "duplicate-relation"
    const val NO_INVERSE_LABEL = "no-inverse-label"
    const val UNSUPPORTED_MEDIA_TYPE = "unsupported-media-type"
    const val PAYLOAD_TOO_LARGE = "payload-too-large"
    const val PACKAGE_REJECTED = "package-rejected"
}

private suspend fun ApplicationCall.respondValidationFailed(errors: JsonElement) =
    respondProblem(ProblemSlug.VALIDATION_FAILED, HttpStatusCode.BadRequest, extra = mapOf("errors" to errors))

private const val PROBLEM_TYPE_PREFIX = "urn:suite-rol-5e:problem:"

/** The request body was not a JSON object (or not valid JSON); answered as `validation-failed` without field errors. */
class MalformedBody : RuntimeException("The request body is not a valid JSON object")

/** A query parameter is not valid (a `value` without one entity type that has types or roles, an unknown `type`). */
class InvalidQuery(
    val parameter: String,
) : RuntimeException("The query parameter $parameter is not valid")

/**
 * An id path parameter (`{campaignId}`, `{locationId}`…) is not a valid id; answered as 404 `not-found`, exactly as
 * an unknown id. Routes throw it instead of responding, because the `404` status handler would replace that response.
 */
class MalformedPathId(
    parameter: String,
) : RuntimeException("The path parameter $parameter is not a valid id")

/**
 * Answers `application/problem+json` of type `urn:suite-rol-5e:problem:<slug>` with [status]
 * and the members of [extra] (such as `errors` or `matches`) next to `type`, `title` and `status`.
 */
suspend fun ApplicationCall.respondProblem(
    slug: String,
    status: HttpStatusCode,
    detail: String? = null,
    extra: Map<String, JsonElement> = emptyMap(),
) {
    val body =
        JsonObject(
            buildMap {
                put("type", JsonPrimitive(PROBLEM_TYPE_PREFIX + slug))
                put("title", JsonPrimitive(status.description))
                put("status", JsonPrimitive(status.value))
                if (detail != null) put("detail", JsonPrimitive(detail))
                putAll(extra)
            },
        )
    respondText(body.toString(), ProblemJson, status)
}

private suspend fun ApplicationCall.respondProblem(status: HttpStatusCode) {
    val body = ProblemDetail(type = "about:blank", title = status.description, status = status.value)
    respondText(json.encodeToString(body), ProblemJson, status)
}
