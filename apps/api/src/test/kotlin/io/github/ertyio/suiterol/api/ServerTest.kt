// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ServerTest {
    private val client = HttpClient.newHttpClient()

    private fun get(
        port: Int,
        path: String,
    ): HttpResponse<String> =
        client.send(
            HttpRequest.newBuilder(URI("http://127.0.0.1:$port$path")).GET().build(),
            HttpResponse.BodyHandlers.ofString(),
        )

    private fun configIn(dir: Path) = AppConfig(LOOPBACK_HOST, 0, dir.resolve("nested").resolve("data"), null)

    @Test
    fun startsOnFreePortCreatesDataDirAndServesSystemInfo() {
        val tmp = Files.createTempDirectory("suite-api-test")
        val config = configIn(tmp)
        val server = startServer(config, AppInfo("suite-rol-5e", "1.2.3"))
        try {
            assertNotEquals(0, server.port)
            assertTrue(config.dataDir.isDirectory())
            val response = get(server.port, "/api/system/info")
            assertEquals(200, response.statusCode())
            val body = Json.parseToJsonElement(response.body()).jsonObject
            assertEquals("suite-rol-5e", body.getValue("name").jsonPrimitive.content)
            assertEquals("1.2.3", body.getValue("version").jsonPrimitive.content)
        } finally {
            server.stop()
        }
    }

    @Test
    fun unknownApiPathIsAProblemDetail() {
        val server = startServer(configIn(Files.createTempDirectory("suite-api-test")), AppInfo("n", "v"))
        try {
            val response = get(server.port, "/api/unknown")
            assertEquals(404, response.statusCode())
            assertTrue(
                response
                    .headers()
                    .firstValue("Content-Type")
                    .get()
                    .startsWith("application/problem+json"),
            )
        } finally {
            server.stop()
        }
    }

    @Test
    fun stopReleasesThePort() {
        val server = startServer(configIn(Files.createTempDirectory("suite-api-test")), AppInfo("n", "v"))
        val port = server.port
        server.stop()
        val dir = Files.createTempDirectory("suite-api-test")
        val again = startServer(AppConfig(LOOPBACK_HOST, port, dir, null), AppInfo("n", "v"))
        try {
            assertEquals(port, again.port)
        } finally {
            again.stop()
        }
    }

    @Test
    fun buildInfoHasNameAndVersionFromGradle() {
        val info = loadAppInfo()
        assertEquals("suite-rol-5e", info.name)
        assertTrue(Regex("""\d+\.\d+\.\d+.*""").matches(info.version), info.version)
    }
}
