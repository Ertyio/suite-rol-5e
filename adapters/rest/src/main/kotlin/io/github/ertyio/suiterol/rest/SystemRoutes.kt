// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

/** `GET /api/system/info` (FR-005). */
fun Route.systemRoutes(appInfo: () -> AppInfo) {
    get("/api/system/info") {
        call.respond(appInfo())
    }
}
