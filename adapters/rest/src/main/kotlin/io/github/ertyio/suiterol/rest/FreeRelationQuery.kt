// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.links.application.DuplicateRelation
import io.github.ertyio.suiterol.features.links.application.FreeRelationNotFound
import io.github.ertyio.suiterol.features.links.application.NoInverseLabel
import io.github.ertyio.suiterol.features.links.application.SameEntity
import io.github.ertyio.suiterol.features.links.domain.RelationClass
import io.github.ertyio.suiterol.features.links.domain.RelationRowFilter
import io.github.ertyio.suiterol.features.links.domain.TypedRelationKind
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

/**
 * The filters of the rows of the section (spec 010 FR-004): the list parameters plus `typedKind` and `kind`
 * (`ALL`, `FREE` or `TYPED`). A bad value throws [MalformedBody] (400), a bad entity id 404.
 */
internal fun ApplicationCall.relationRowFilter() =
    RelationRowFilter(
        entityId = filterEntity("entityId"),
        otherEntityId = filterEntity("otherEntityId"),
        categoryKey = request.queryParameters["category"]?.let(::relationKey),
        typedKind =
            request.queryParameters["typedKind"]?.let { name ->
                TypedRelationKind.entries.firstOrNull { it.name == name } ?: throw MalformedBody()
            },
        validity = request.queryParameters["validity"]?.toValidity(),
        kind =
            request.queryParameters["kind"]?.let { name ->
                RelationClass.entries.firstOrNull { it.name == name } ?: throw MalformedBody()
            } ?: RelationClass.ALL,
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
