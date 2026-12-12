// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import io.github.ertyio.suiterol.rest.CampaignGateway
import io.github.ertyio.suiterol.rest.campaignRoutes
import io.github.ertyio.suiterol.rest.characterClassRoutes
import io.github.ertyio.suiterol.rest.characterRoutes
import io.github.ertyio.suiterol.rest.classificationRoutes
import io.github.ertyio.suiterol.rest.conceptRoutes
import io.github.ertyio.suiterol.rest.deletionRoutes
import io.github.ertyio.suiterol.rest.freeRelationRoutes
import io.github.ertyio.suiterol.rest.holdingRoutes
import io.github.ertyio.suiterol.rest.imageRoutes
import io.github.ertyio.suiterol.rest.informationRoutes
import io.github.ertyio.suiterol.rest.installProblemDetails
import io.github.ertyio.suiterol.rest.itemRoutes
import io.github.ertyio.suiterol.rest.knowledgeRoutes
import io.github.ertyio.suiterol.rest.linkRoutes
import io.github.ertyio.suiterol.rest.locationRoutes
import io.github.ertyio.suiterol.rest.npcRoutes
import io.github.ertyio.suiterol.rest.organizationRoutes
import io.github.ertyio.suiterol.rest.playerCharacterRoutes
import io.github.ertyio.suiterol.rest.portabilityRoutes
import io.github.ertyio.suiterol.rest.relationRoutes
import io.github.ertyio.suiterol.rest.searchRoutes
import io.github.ertyio.suiterol.rest.systemRoutes
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.connector
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import java.nio.file.Files

/**
 * Composition root of the HTTP API: installs plugins and routes. `web` adds the frontend,
 * which is never part of the OpenAPI contract.
 */
fun Application.apiModule(
    appInfo: AppInfo,
    web: WebSource? = null,
    gateway: CampaignGateway? = null,
) {
    install(ContentNegotiation) { json() }
    installProblemDetails()
    routing {
        systemRoutes { appInfo }
        gateway?.let {
            campaignRoutes(it)
            locationRoutes(it)
            npcRoutes(it)
            playerCharacterRoutes(it)
            organizationRoutes(it)
            conceptRoutes(it)
            itemRoutes(it)
            characterClassRoutes(it)
            characterRoutes(it)
            knowledgeRoutes(it)
            informationRoutes(it)
            linkRoutes(it)
            relationRoutes(it)
            holdingRoutes(it)
            freeRelationRoutes(it)
            searchRoutes(it)
            classificationRoutes(it)
            deletionRoutes(it)
            imageRoutes(it)
            portabilityRoutes(it)
        }
        web?.let { staticWebRoutes(it) }
    }
}

/**
 * Creates the data folder if missing (FR-008) and starts the CIO server on `config.host:config.port`.
 * Used by `main` and by acceptance tests (port 0 picks a free port).
 */
fun startServer(
    config: AppConfig,
    appInfo: AppInfo = loadAppInfo(),
): RunningServer {
    Files.createDirectories(config.dataDir)
    val composition = Composition(config.dataDir)
    val server =
        embeddedServer(
            factory = CIO,
            configure = {
                connector {
                    host = config.host
                    port = config.port
                }
            },
        ) {
            apiModule(appInfo, resolveWebSource(config.webDir), composition)
        }
    server.start(wait = false)
    val port =
        runBlocking {
            server.engine
                .resolvedConnectors()
                .first()
                .port
        }
    return RunningServer(port, server, composition)
}
