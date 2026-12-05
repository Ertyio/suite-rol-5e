// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.information.application.CanonFilter
import io.github.ertyio.suiterol.features.information.application.InfoFilter
import io.ktor.server.application.ApplicationCall
import kotlin.uuid.Uuid

private fun ApplicationCall.flagParameter(name: String): Boolean? =
    request.queryParameters[name]?.let { it.toBooleanStrictOrNull() ?: throw MalformedBody() }

private fun ApplicationCall.canonParameter(): CanonFilter? =
    request.queryParameters["canon"]?.let { value ->
        CanonFilter.entries.firstOrNull { it.name == value } ?: throw MalformedBody()
    }

private fun ApplicationCall.entityParameter(): Uuid? =
    request.queryParameters["entityId"]?.let { value ->
        runCatching { Uuid.parse(value) }.getOrNull()
            ?: throw MalformedBody()
    }

/** Reads the filters of the view from the query; an unknown value throws [MalformedBody] (400). */
internal fun ApplicationCall.infoFilter(): InfoFilter =
    InfoFilter(canonParameter(), flagParameter("rumor"), flagParameter("linked"), entityParameter())

/** The `{infoId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.infoIdOrNotFound(): Uuid = pathId("infoId")

/** The `{entityId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.entityIdOrNotFound(): Uuid = pathId("entityId")

private fun ApplicationCall.pathId(name: String): Uuid =
    parameters[name]?.let { runCatching { Uuid.parse(it) }.getOrNull() } ?: throw MalformedPathId(name)
