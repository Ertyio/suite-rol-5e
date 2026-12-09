// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoutesTest {
    private fun Application.testModule(extra: io.ktor.server.routing.Routing.() -> Unit = {}) {
        install(ContentNegotiation) { json() }
        installProblemDetails()
        routing {
            systemRoutes { AppInfo("suite-rol-5e", "9.9.9") }
            extra()
        }
    }

    private fun parse(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    @Test
    fun systemInfoReturnsNameAndVersion() =
        testApplication {
            application { testModule() }
            val response = client.get("/api/system/info")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(ContentType.Application.Json, response.contentType()?.withoutParameters())
            val body = parse(response.bodyAsText())
            assertEquals(setOf("name", "version"), body.keys)
            assertEquals("suite-rol-5e", body.getValue("name").jsonPrimitive.content)
            assertEquals("9.9.9", body.getValue("version").jsonPrimitive.content)
        }

    @Test
    fun unknownApiPathReturnsProblemDetails() =
        testApplication {
            application { testModule() }
            val response = client.get("/api/nothing/here")
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertEquals(ProblemJson, response.contentType()?.withoutParameters())
            val body = parse(response.bodyAsText())
            assertEquals("about:blank", body.getValue("type").jsonPrimitive.content)
            assertEquals("Not Found", body.getValue("title").jsonPrimitive.content)
            assertEquals(404, body.getValue("status").jsonPrimitive.int)
            assertFalse(body.containsKey("detail"))
        }

    @Test
    fun bareApiPathReturnsProblemDetails() =
        testApplication {
            application { testModule() }
            val response = client.get("/api")
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertEquals(ProblemJson, response.contentType()?.withoutParameters())
        }

    @Test
    fun wrongMethodOnExistingApiPathIsAProblemToo() =
        testApplication {
            application { testModule() }
            val response = client.post("/api/system/info")
            assertTrue(response.status.value in 404..405)
            assertEquals(ProblemJson, response.contentType()?.withoutParameters())
        }

    @Test
    fun pathsThatMerelyStartWithApiAreNotApiPaths() =
        testApplication {
            application { testModule() }
            val response = client.get("/apix")
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertTrue(response.contentType()?.withoutParameters() != ProblemJson)
        }

    @Test
    fun nonApiUnknownPathIsNotAProblem() =
        testApplication {
            application { testModule() }
            val response = client.get("/somewhere")
            assertEquals(HttpStatusCode.NotFound, response.status)
            assertTrue(response.contentType()?.withoutParameters() != ProblemJson)
        }

    @Test
    fun unhandledExceptionReturnsProblem500() =
        testApplication {
            application { testModule { get("/api/boom") { error("secret internals") } } }
            val response = client.get("/api/boom")
            assertEquals(HttpStatusCode.InternalServerError, response.status)
            assertEquals(ProblemJson, response.contentType()?.withoutParameters())
            val body = parse(response.bodyAsText())
            assertEquals("Internal Server Error", body.getValue("title").jsonPrimitive.content)
            assertEquals(500, body.getValue("status").jsonPrimitive.int)
            assertFalse(response.bodyAsText().contains("secret internals"))
        }

    @Test
    fun isApiPathMatchesOnlyTheApiSubtree() {
        assertTrue(isApiPath("/api"))
        assertTrue(isApiPath("/api/x"))
        assertFalse(isApiPath("/apix"))
        assertFalse(isApiPath("/"))
        assertFalse(isApiPath("/x/api"))
    }

    /** A gateway that must not be reached: the parameters are validated before the campaign is opened. */
    private val unreachableGateway =
        object : CampaignGateway {
            override val campaigns: CampaignUseCases get() = error("not reached")

            override val portability: PortabilityUseCases get() = error("not reached")

            override fun <T> inCampaign(
                campaignId: io.github.ertyio.suiterol.core.campaign.domain.CampaignId,
                block: (CampaignServices) -> T,
            ): T = error("not reached")
        }

    @Test
    fun searchRefusesInvalidSuggestionParameters() =
        testApplication {
            application { testModule { searchRoutes(unreachableGateway) } }
            val campaign = "0190a4a0-0000-7000-8000-000000000001"
            listOf("match=fuzzy", "limit=0", "limit=51", "limit=many", "exclude=nope").forEach { query ->
                val response = client.get("/api/campaigns/$campaign/search?q=eli&$query")
                assertEquals(HttpStatusCode.BadRequest, response.status, query)
            }
        }
}
