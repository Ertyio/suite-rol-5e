// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StaticWebTest {
    private fun webDir(): Path {
        val dir = Files.createTempDirectory("suite-web-test")
        Files.writeString(dir.resolve("index.html"), "<html>INDEX</html>")
        Files.createDirectories(dir.resolve("assets"))
        Files.writeString(dir.resolve("assets").resolve("app.js"), "console.log('app');")
        return dir
    }

    @Test
    fun servesAnExistingAsset() =
        testApplication {
            application { apiModule(AppInfo("n", "v"), resolveWebSource(webDir())) }
            val response = client.get("/assets/app.js")
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals("console.log('app');", response.bodyAsText())
            assertEquals(ContentType.Text.JavaScript.contentType, response.contentType()?.contentType)
        }

    @Test
    fun rootAndUnknownNonApiPathsReturnIndex() =
        testApplication {
            application { apiModule(AppInfo("n", "v"), resolveWebSource(webDir())) }
            for (path in listOf("/", "/campaigns/x", "/assets/missing.js")) {
                val response = client.get(path)
                assertEquals(HttpStatusCode.OK, response.status, path)
                assertEquals("<html>INDEX</html>", response.bodyAsText(), path)
            }
        }

    @Test
    fun unknownApiPathStaysAProblemDetail() =
        testApplication {
            application { apiModule(AppInfo("n", "v"), resolveWebSource(webDir())) }
            for (path in listOf("/api/unknown", "/api")) {
                val response = client.get(path)
                assertEquals(HttpStatusCode.NotFound, response.status, path)
                assertTrue(response.contentType().toString().startsWith("application/problem+json"), path)
            }
        }

    @Test
    fun apiRoutesWinOverTheFallback() =
        testApplication {
            application { apiModule(AppInfo("n", "1.0"), resolveWebSource(webDir())) }
            assertTrue(client.get("/api/system/info").bodyAsText().contains("\"version\":\"1.0\""))
        }

    @Test
    fun pathTraversalIsNotServed() =
        testApplication {
            val dir = webDir()
            Files.writeString(dir.resolveSibling("secret-" + dir.fileName + ".txt"), "SECRET")
            application { apiModule(AppInfo("n", "v"), resolveWebSource(dir)) }
            val response = client.get("/..%2fsecret-" + dir.fileName + ".txt")
            assertTrue(!response.bodyAsText().contains("SECRET"))
        }

    @Test
    fun withoutAnyWebFolderTheApiStillWorks() =
        testApplication {
            application { apiModule(AppInfo("n", "v"), resolveWebSource(Files.createTempDirectory("suite-empty-web"))) }
            assertEquals(HttpStatusCode.OK, client.get("/api/system/info").status)
            assertEquals(HttpStatusCode.NotFound, client.get("/campaigns/x").status)
        }
}
