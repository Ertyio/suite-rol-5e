// SPDX-License-Identifier: AGPL-3.0-or-later
// Test code: long scenarios and fixtures read better whole.
@file:Suppress("LongMethod", "NestedBlockDepth", "MaxLineLength", "MagicNumber")

package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.portability.application.CampaignPorting
import io.github.ertyio.suiterol.features.portability.application.ImportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.PackageInput
import io.github.ertyio.suiterol.features.portability.application.PortingContext
import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.request.forms.ChannelProvider
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLDecoder
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/** Spec 013: the routes of the export and import, over the real composition and campaign folders. */
class PortabilityRoutesTest {
    private val packageRejected = "urn:suite-rol-5e:problem:package-rejected"
    private val tooLarge = "urn:suite-rol-5e:problem:payload-too-large"

    private class Fixture(
        val composition: Composition,
        val dataDir: Path,
        val world: SeededWorld,
    ) {
        val campaignFolders: List<String>
            get() =
                dataDir
                    .resolve("campaigns")
                    .listDirectoryEntries()
                    .map { it.fileName.toString() }
                    .sorted()

        val tempFiles: List<Path>
            get() =
                dataDir.resolve("tmp").let {
                    if (it.exists()) {
                        Files.walk(it).use { s ->
                            s.filter(Files::isRegularFile).toList()
                        }
                    } else {
                        emptyList()
                    }
                }
    }

    private fun withFixture(block: suspend ApplicationTestBuilder.(Fixture) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-portability-routes")
        try {
            Composition(dataDir).use { composition ->
                val world = PortabilityFixtures.seed(composition)
                testApplication {
                    application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                    block(Fixture(composition, dataDir, world))
                }
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private fun json(response: String): JsonObject = Json.parseToJsonElement(response).jsonObject

    private suspend fun ApplicationTestBuilder.exportOf(campaign: CampaignId): HttpResponse =
        client.get("/api/campaigns/$campaign/export")

    @Test
    fun `the export is a zip attachment named after the campaign`() =
        withFixture { f ->
            val response = exportOf(f.world.campaign)
            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(ContentType.Application.Zip, response.contentType()?.withoutParameters())
            val header = response.headers[HttpHeaders.ContentDisposition].orEmpty()
            assertTrue(header.startsWith("attachment;"), header)
            assertContains(header, "filename=\"La Costa Rota.zip\"")
            assertContains(header, "filename*=UTF-8''La%20Costa%20Rota.zip")
            val files = PortabilityFixtures.readZip(response.bodyAsBytes())
            assertContains(files.keys, "Campaña.md")
            assertContains(files.keys, "pnjs/Elira.md")
            assertContains(files.keys, "FORMATO.md")
            assertTrue(f.tempFiles.isEmpty(), "temporary files left: ${f.tempFiles}")
        }

    @Test
    fun `an accented name has an ASCII fallback and the exact name in filename star`() =
        withFixture { f ->
            val campaign =
                f.composition.campaigns
                    .create("Ñandú: «la costa»", null)
                    .id
            val header = exportOf(campaign).headers[HttpHeaders.ContentDisposition].orEmpty()
            val plain =
                Regex("""filename="([^"]*)"""")
                    .find(header)
                    ?.groupValues
                    ?.get(1)
                    .orEmpty()
            assertTrue(plain.all { it.code in 0x20..0x7E }, "non-ASCII fallback '$plain'")
            val encoded =
                Regex("""filename\*=UTF-8''([^;]+)""")
                    .find(header)
                    ?.groupValues
                    ?.get(1)
                    .orEmpty()
            assertEquals("Ñandú- «la costa».zip", URLDecoder.decode(encoded, Charsets.UTF_8))
        }

    @Test
    fun `exporting an unknown or malformed campaign is a 404 problem`() =
        withFixture {
            for (id in listOf(Uuid.generateV7().toString(), "no-es-un-id")) {
                val response = client.get("/api/campaigns/$id/export")
                assertEquals(HttpStatusCode.NotFound, response.status)
                assertEquals(
                    "urn:suite-rol-5e:problem:not-found",
                    json(response.bodyAsText())["type"]?.jsonPrimitive?.content,
                )
            }
        }

    @Test
    fun `checking a package answers its report and creates nothing`() =
        withFixture { f ->
            val bytes = exportOf(f.world.campaign).bodyAsBytes()
            val before = f.campaignFolders
            val response = client.postPackage("/api/campaigns/import/check", bytes)
            assertEquals(HttpStatusCode.OK, response.status)
            val body = json(response.bodyAsText())
            assertTrue(body.getValue("importable").jsonPrimitive.boolean)
            assertTrue(body.getValue("errors").jsonArray.isEmpty())
            assertEquals(before, f.campaignFolders)
            assertEquals(
                1,
                f.composition.campaigns
                    .list()
                    .size,
            )
            assertTrue(f.tempFiles.isEmpty())
        }

    @Test
    fun `checking a package with errors lists them with file, line and message`() =
        withFixture { f ->
            val files = PortabilityFixtures.readZip(exportOf(f.world.campaign).bodyAsBytes())
            val elira =
                files
                    .getValue(
                        "pnjs/Elira.md",
                    ).decodeToString()
                    .replace("tipo: pnj\n", "tipo: pnj\nestado_narrativo: perdida\n")
            files["pnjs/Elira.md"] = elira.encodeToByteArray()
            val response = client.postPackage("/api/campaigns/import/check", PortabilityFixtures.zipOf(files))
            assertEquals(HttpStatusCode.OK, response.status)
            val body = json(response.bodyAsText())
            assertFalse(body.getValue("importable").jsonPrimitive.boolean, "$body\n$elira")
            val error =
                body
                    .getValue("errors")
                    .jsonArray
                    .single()
                    .jsonObject
            assertEquals("pnjs/Elira.md", error.getValue("file").jsonPrimitive.content)
            assertTrue(
                error
                    .getValue("line")
                    .jsonPrimitive.content
                    .toInt() > 1,
            )
            assertContains(error.getValue("message").jsonPrimitive.content, "perdida")
        }

    @Test
    fun `importing creates a campaign that opens, with the same entities, and a second import gets a new name`() =
        withFixture { f ->
            val bytes = exportOf(f.world.campaign).bodyAsBytes()
            val first = client.postPackage("/api/campaigns/import", bytes)
            assertEquals(HttpStatusCode.Created, first.status, first.bodyAsText())
            val created = json(first.bodyAsText()).getValue("campaign").jsonObject
            assertEquals("La Costa Rota (importada)", created.getValue("name").jsonPrimitive.content)
            assertTrue(json(first.bodyAsText()).getValue("warnings").jsonArray.isEmpty())
            val second = client.postPackage("/api/campaigns/import", bytes)
            assertEquals(
                "La Costa Rota (importada 2)",
                json(second.bodyAsText())
                    .getValue("campaign")
                    .jsonObject
                    .getValue("name")
                    .jsonPrimitive.content,
            )
            val id = created.getValue("id").jsonPrimitive.content
            val details = client.get("/api/campaigns/$id")
            assertEquals(HttpStatusCode.OK, details.status)
            val contents = json(details.bodyAsText()).getValue("contents").jsonObject
            assertEquals(
                2,
                contents
                    .getValue("npcs")
                    .jsonPrimitive.content
                    .toInt(),
            )
            assertEquals(
                2,
                contents
                    .getValue("pcs")
                    .jsonPrimitive.content
                    .toInt(),
            )
            assertEquals(
                3,
                f.composition.campaigns
                    .list()
                    .size,
            )
            assertTrue(f.tempFiles.isEmpty())
        }

    @Test
    fun `the mentions of an imported text are links again`() =
        withFixture { f ->
            val response = client.postPackage("/api/campaigns/import", exportOf(f.world.campaign).bodyAsBytes())
            val id =
                json(response.bodyAsText())
                    .getValue("campaign")
                    .jsonObject
                    .getValue("id")
                    .jsonPrimitive.content
            // The information item is also about Elira, so her list leaves it out (spec 007 FR-006): look at the places.
            val mentions = client.get("/api/campaigns/$id/entities/${f.world.puertoGris}/mentioned-in")
            assertEquals(HttpStatusCode.OK, mentions.status, mentions.bodyAsText())
            val sources =
                Json.parseToJsonElement(mentions.bodyAsText()).jsonArray.map {
                    it.jsonObject
                        .getValue("source")
                        .jsonObject
                        .getValue("name")
                        .jsonPrimitive.content
                }
            assertEquals(setOf("Elira", "Faro Viejo", "Forjador de ecos", "Lengua de las Mareas"), sources.toSet())
        }

    @Test
    fun `a package with errors is a 400 package-rejected with every error and creates nothing`() =
        withFixture { f ->
            val files = PortabilityFixtures.readZip(exportOf(f.world.campaign).bodyAsBytes())
            files["Campaña.md"] = "sin cabecera".encodeToByteArray()
            files["pnjs/Elira.md"] = "sin cabecera".encodeToByteArray()
            val before = f.campaignFolders
            val response = client.postPackage("/api/campaigns/import", PortabilityFixtures.zipOf(files))
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertEquals(ProblemTypes.json, response.contentType()?.withoutParameters())
            val body = json(response.bodyAsText())
            assertEquals(packageRejected, body.getValue("type").jsonPrimitive.content)
            val files2 =
                body.getValue("errors").jsonArray.map {
                    it.jsonObject
                        .getValue("file")
                        .jsonPrimitive.content
                }
            assertContains(files2, "Campaña.md")
            assertContains(files2, "pnjs/Elira.md")
            assertEquals(before, f.campaignFolders)
            assertTrue(f.tempFiles.isEmpty())
        }

    @Test
    fun `a file that is not a zip is a 400 package-rejected`() =
        withFixture { f ->
            val response = client.postPackage("/api/campaigns/import", "notas".encodeToByteArray())
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertEquals(packageRejected, json(response.bodyAsText()).getValue("type").jsonPrimitive.content)
            assertEquals(
                1,
                f.composition.campaigns
                    .list()
                    .size,
            )
            assertTrue(f.tempFiles.isEmpty())
        }

    @Test
    fun `a body without the part file, or that is not multipart, is a 400`() =
        withFixture {
            for (path in listOf("/api/campaigns/import", "/api/campaigns/import/check")) {
                val other = client.postPackage(path, ByteArray(10), partName = "otro")
                assertEquals(HttpStatusCode.BadRequest, other.status)
                assertEquals(
                    "urn:suite-rol-5e:problem:validation-failed",
                    json(other.bodyAsText()).getValue("type").jsonPrimitive.content,
                )
                val plain =
                    client.post(path) {
                        contentType(ContentType.Application.Json)
                        setBody("{}")
                    }
                assertEquals(HttpStatusCode.BadRequest, plain.status)
            }
        }

    @Test
    fun `a declared length over 1 GiB is a 413 before the body is read`() =
        withFixture { f ->
            for (path in listOf("/api/campaigns/import", "/api/campaigns/import/check")) {
                val response =
                    client.post(path) {
                        contentType(ContentType.MultiPart.FormData.withParameter("boundary", "x"))
                        setBody(DeclaredLength(GIB + 1))
                    }
                assertEquals(HttpStatusCode.PayloadTooLarge, response.status)
                val body = json(response.bodyAsText())
                assertEquals(tooLarge, body.getValue("type").jsonPrimitive.content)
                assertEquals("El fichero supera el límite de 1 GB", body.getValue("detail").jsonPrimitive.content)
            }
            assertEquals(
                1,
                f.composition.campaigns
                    .list()
                    .size,
            )
            assertTrue(f.tempFiles.isEmpty())
        }

    @Test
    fun `over a real socket, a declared length over 1 GiB is answered before the body is sent`() {
        val dataDir = Files.createTempDirectory("suite-portability-socket")
        try {
            val running = startServer(AppConfig(LOOPBACK_HOST, 0, dataDir, null), AppInfo("suite-rol-5e", "0"))
            try {
                for (path in listOf("/api/campaigns/import", "/api/campaigns/import/check")) {
                    java.net.Socket(LOOPBACK_HOST, running.port).use { socket ->
                        socket.soTimeout = SOCKET_TIMEOUT_MS
                        val head =
                            "POST $path HTTP/1.1\r\nHost: $LOOPBACK_HOST\r\n" +
                                "Content-Type: multipart/form-data; boundary=x\r\n" +
                                "Content-Length: ${GIB + 1}\r\nConnection: close\r\n\r\n"
                        socket.getOutputStream().apply {
                            write(head.toByteArray(Charsets.US_ASCII))
                            flush()
                        }
                        // The body is never sent: the client ends its side, as a browser that saw the 413 would.
                        socket.shutdownOutput()
                        val received = socket.getInputStream().readBytes()
                        val answer = String(received, Charsets.UTF_8)
                        assertTrue(answer.startsWith("HTTP/1.1 413"), answer)
                        assertContains(answer, "El fichero supera el límite de 1 GB")
                    }
                }
            } finally {
                running.stop()
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `a body that grows over 1 GiB without declaring it is a 413 and leaves no file`() =
        withFixture { f ->
            val channel = ByteChannel()
            val writer =
                CoroutineScope(Dispatchers.IO).launch {
                    val chunk = ByteArray(CHUNK)
                    repeat(((GIB + 1) / CHUNK + 1).toInt()) { channel.writeFully(chunk) }
                    channel.close()
                }
            val response =
                client.submitFormWithBinaryData(
                    "/api/campaigns/import/check",
                    formData {
                        append(
                            "file",
                            ChannelProvider { channel },
                            Headers.build { append(HttpHeaders.ContentDisposition, "filename=\"enorme.zip\"") },
                        )
                    },
                )
            writer.cancel()
            assertEquals(HttpStatusCode.PayloadTooLarge, response.status)
            assertEquals(tooLarge, json(response.bodyAsText()).getValue("type").jsonPrimitive.content)
            assertTrue(f.tempFiles.isEmpty(), "temporary files left: ${f.tempFiles}")
        }

    @Test
    fun `a failure after the campaign was prepared leaves no campaign folder and no temporary file`() {
        val dataDir = Files.createTempDirectory("suite-portability-failure")
        try {
            Composition(dataDir).use { composition ->
                val world = PortabilityFixtures.seed(composition)
                val bytes = exportBytes(composition, world.campaign)
                val failing =
                    object : CampaignPorting by composition {
                        override fun <T> run(
                            campaignId: Uuid,
                            block: (PortingContext) -> T,
                        ): T {
                            composition.run(campaignId, block)
                            error("the disk filled up")
                        }
                    }
                val import =
                    ImportCampaignPackage(
                        failing,
                        composition.packageArchives,
                        composition.frontMatter,
                        composition.importedCampaigns,
                    )
                val before =
                    dataDir
                        .resolve("campaigns")
                        .listDirectoryEntries()
                        .map { it.fileName.toString() }
                        .sorted()
                assertFailsWith<IllegalStateException> { import(inputOf(bytes)) }
                val after =
                    dataDir
                        .resolve("campaigns")
                        .listDirectoryEntries()
                        .map { it.fileName.toString() }
                        .sorted()
                assertEquals(before, after)
                assertEquals(1, composition.campaigns.list().size)
                assertTrue(dataDir.resolve("tmp").listDirectoryEntries().isEmpty())
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    @Test
    fun `the temporary folder is emptied at start-up`() {
        val dataDir = Files.createTempDirectory("suite-portability-tmp")
        try {
            val tmp = Files.createDirectories(dataDir.resolve("tmp").resolve("sub"))
            Files.writeString(tmp.resolve("left.zip"), "x")
            Files.writeString(dataDir.resolve("tmp").resolve("other.tmp"), "x")
            Composition(dataDir).use { assertTrue(dataDir.resolve("tmp").listDirectoryEntries().isEmpty()) }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private fun exportBytes(
        composition: Composition,
        campaign: CampaignId,
    ): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        composition.portability.exportCampaign(campaign.value).use { exported ->
            exported.writeTo { buffer, offset, length -> out.write(buffer, offset, length) }
        }
        return out.toByteArray()
    }

    private fun inputOf(bytes: ByteArray): PackageInput {
        val stream = bytes.inputStream()
        return PackageInput { buffer -> stream.read(buffer) }
    }

    private companion object {
        const val GIB = 1L shl 30
        const val CHUNK = 1 shl 20
        const val SOCKET_TIMEOUT_MS = 10_000
    }
}

private object ProblemTypes {
    val json = ContentType("application", "problem+json")
}

/** A request body that declares [length] bytes and has none to send. */
private class DeclaredLength(
    length: Long,
) : io.ktor.http.content.OutgoingContent.ReadChannelContent() {
    override val contentLength: Long = length

    override fun readFrom(): io.ktor.utils.io.ByteReadChannel =
        io.ktor.utils.io
            .ByteReadChannel(ByteArray(0))
}
