// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.features.playercharacters.application.PcChanges
import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

/** Spec 011 FR-010: `GET /locations/{locationId}/player-characters` (200, 400, 404). */
class PcsAtLocationRoutesTest {
    @Test
    fun `lists the PCs of a location, with the contained ones on request`() {
        withData { composition, campaign, port, cellar ->
            testApplication {
                application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                val base = "/api/campaigns/$campaign/locations/$port/player-characters"

                val own = Json.parseToJsonElement(client.get(base).bodyAsText()).jsonArray
                assertEquals(listOf("Borin"), own.names())
                assertEquals(
                    false,
                    own[0]
                        .jsonObject
                        .getValue("pc")
                        .jsonObject
                        .getValue("active")
                        .jsonPrimitive.boolean,
                )

                val response = client.get("$base?includeContained=true")
                assertEquals(HttpStatusCode.OK, response.status)
                val all = Json.parseToJsonElement(response.bodyAsText()).jsonArray
                assertEquals(listOf("Borin", "Mira"), all.names())
                val mira = all[1].jsonObject
                assertEquals(
                    cellar.toString(),
                    mira
                        .getValue("location")
                        .jsonObject
                        .getValue("id")
                        .jsonPrimitive.content,
                )
                assertEquals(1, mira.getValue("relativePath").jsonArray.size)
            }
        }
    }

    @Test
    fun `a non boolean includeContained is a 400`() {
        withData { composition, campaign, port, _ ->
            testApplication {
                application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                val response =
                    client.get(
                        "/api/campaigns/$campaign/locations/$port/player-characters?includeContained=maybe",
                    )
                assertEquals(HttpStatusCode.BadRequest, response.status)
            }
        }
    }

    @Test
    fun `an unknown campaign or location is a 404`() {
        withData { composition, campaign, port, _ ->
            testApplication {
                application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                val unknownLocation =
                    client.get(
                        "/api/campaigns/$campaign/locations/${Uuid.random()}/player-characters",
                    )
                assertEquals(HttpStatusCode.NotFound, unknownLocation.status)
                val unknownCampaign = client.get("/api/campaigns/${Uuid.random()}/locations/$port/player-characters")
                assertEquals(HttpStatusCode.NotFound, unknownCampaign.status)
            }
        }
    }

    private fun JsonArray.names() =
        map {
            it.jsonObject
                .getValue("pc")
                .jsonObject
                .getValue("name")
                .jsonPrimitive.content
        }

    private fun withData(block: (Composition, String, Uuid, Uuid) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-pcs-at-location")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Rutas", null).id
                val (port, cellar) =
                    composition.inCampaign(campaign) { services ->
                        val port =
                            services.locations
                                .create(NewLocation("Puerto Gris"))
                                .location.id
                        val cellar =
                            services.locations
                                .create(NewLocation("Bodega", parentId = port))
                                .location.id
                        val mira = services.playerCharacters.create(NewPc("Mira")).id
                        val borin = services.playerCharacters.create(NewPc("Borin")).id
                        services.playerCharacters.update(borin, PcChanges(active = false))
                        services.links.addPcFrequents(mira, cellar)
                        services.links.addPcFrequents(borin, port)
                        port to cellar
                    }
                block(composition, campaign.toString(), port, cellar)
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }
}
