// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.path
import io.ktor.server.response.respondText
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** RFC 9457 Problem Details body. */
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
        exception<Throwable> { call, cause ->
            call.application.environment.log
                .error("Unhandled exception", cause)
            call.respondProblem(HttpStatusCode.InternalServerError)
        }
    }
}

private suspend fun io.ktor.server.application.ApplicationCall.respondProblem(status: HttpStatusCode) {
    val body = ProblemDetail(type = "about:blank", title = status.description, status = status.value)
    respondText(json.encodeToString(body), ProblemJson, status)
}
