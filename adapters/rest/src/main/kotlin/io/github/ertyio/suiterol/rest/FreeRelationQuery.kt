// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.links.application.DuplicateRelation
import io.github.ertyio.suiterol.features.links.application.FreeRelationNotFound
import io.github.ertyio.suiterol.features.links.application.NoInverseLabel
import io.github.ertyio.suiterol.features.links.application.SameEntity
import io.github.ertyio.suiterol.features.links.domain.FreeRelationFilter
import io.github.ertyio.suiterol.features.links.domain.relationKey
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import kotlinx.serialization.json.JsonPrimitive
import kotlin.uuid.Uuid

/** The `{relationId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.relationIdOrNotFound(): Uuid = pathIdOrNotFound("relationId")

private fun ApplicationCall.filterEntity(name: String): Uuid? =
    request.queryParameters[name]?.let { runCatching { Uuid.parse(it) }.getOrNull() ?: throw MalformedPathId(name) }

/** The filters of the list from the query: a bad `validity` throws [MalformedBody] (400), a bad entity id 404. */
internal fun ApplicationCall.freeRelationFilter() =
    FreeRelationFilter(
        entityId = filterEntity("entityId"),
        otherEntityId = filterEntity("otherEntityId"),
        categoryKey = request.queryParameters["category"]?.let(::relationKey),
        validity = request.queryParameters["validity"]?.toValidity(),
    )

/** Maps the errors of the free relations to problems; called by [installProblemDetails]. */
internal fun StatusPagesConfig.freeRelationProblems() {
    exception<FreeRelationNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<SameEntity> { call, _ ->
        call.respondProblem(ProblemSlug.SAME_ENTITY, HttpStatusCode.BadRequest)
    }
    exception<NoInverseLabel> { call, _ ->
        call.respondProblem(ProblemSlug.NO_INVERSE_LABEL, HttpStatusCode.BadRequest)
    }
    exception<DuplicateRelation> { call, cause ->
        call.respondProblem(
            ProblemSlug.DUPLICATE_RELATION,
            HttpStatusCode.Conflict,
            extra = mapOf("existingId" to JsonPrimitive(cause.existingId.toString())),
        )
    }
}
