// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/** Spec 012: the routes of the images and of the portraits, over the real composition and campaign folders. */
class ImageRoutesTest {
    private val unsupported = "urn:suite-rol-5e:problem:unsupported-media-type"
    private val tooLarge = "urn:suite-rol-5e:problem:payload-too-large"

    private class Fixture(
        val composition: Composition,
        val dataDir: Path,
        val campaign: CampaignId,
        val elira: Uuid,
        val kael: Uuid,
    ) {
        val base = "/api/campaigns/$campaign"
        val imagesFolder: Path = dataDir.resolve("campaigns").resolve(campaign.toString()).resolve("images")
    }

    private fun withFixture(block: suspend ApplicationTestBuilder.(Fixture) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-image-routes")
        try {
            Composition(dataDir).use { composition ->
                val campaign = composition.campaigns.create("Imágenes", null).id
                val (elira, kael) =
                    composition.inCampaign(campaign) { services ->
                        services.npcs.create(NewNpc("Elira")).id to services.playerCharacters.create(NewPc("Kael")).id
                    }
                testApplication {
                    application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                    block(Fixture(composition, dataDir, campaign, elira, kael))
                }
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private suspend fun HttpResponse.json(): JsonObject = Json.parseToJsonElement(bodyAsText()).jsonObject

    private suspend fun HttpResponse.jsonArray(): JsonArray = Json.parseToJsonElement(bodyAsText()).jsonArray

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

    private fun JsonObject.portrait(): String? =
        this["portraitImageId"]
            ?.takeUnless {
                it is JsonNull
            }?.jsonPrimitive
            ?.content

    private suspend fun HttpClient.putPortrait(
        path: String,
        imageId: String,
    ) = put(path) {
        contentType(ContentType.Application.Json)
        setBody("""{"imageId":"$imageId"}""")
    }

    private suspend fun HttpResponse.imageId(): String = json().getValue("image").jsonObject.text("id")

    private fun Fixture.files(): List<String> =
        if (imagesFolder.exists()) {
            Files.list(imagesFolder).use { list ->
                list.map { it.name }.toList()
            }
        } else {
            emptyList()
        }

    @Test
    fun `uploads an image, which is then listed and served with its own headers`() =
        withFixture { f ->
            val bytes = ImageSamples.png(1)
            val response = client.uploadImage(f.campaign, "boceto-taberna.png", bytes)
            assertEquals(HttpStatusCode.Created, response.status)
            val body = response.json()
            assertFalse(body.getValue("existing").jsonPrimitive.boolean)
            val image = body.getValue("image").jsonObject
            assertEquals("boceto-taberna", image.text("name"))
            assertEquals("PNG", image.text("format"))
            assertEquals(bytes.size.toString(), image.text("sizeBytes"))
            assertEquals(JsonArray(emptyList()), image.getValue("usedBy"))
            val id = image.text("id")
            assertEquals(listOf("$id.png"), f.files())

            val content = client.get("${f.base}/images/$id/content")
            assertEquals(HttpStatusCode.OK, content.status)
            assertContentEquals(bytes, content.bodyAsBytes())
            assertEquals("image/png", content.headers[HttpHeaders.ContentType])
            assertEquals("nosniff", content.headers["X-Content-Type-Options"])
            assertEquals("private, max-age=31536000, immutable", content.headers[HttpHeaders.CacheControl])
            val etag = content.headers[HttpHeaders.ETag]
            assertTrue(etag != null && etag.startsWith("\"") && etag.endsWith("\""))

            val gallery = client.get("${f.base}/images").jsonArray()
            assertEquals(listOf(id), gallery.map { it.jsonObject.text("id") })
        }

    @Test
    fun `each format is stored with its own media type`() =
        withFixture { f ->
            val jpeg = client.uploadImage(f.campaign, "retrato.PNG", ImageSamples.jpeg(1)).imageId()
            val webp = client.uploadImage(f.campaign, "mapa.webp", ImageSamples.webp(1)).imageId()
            assertEquals("image/jpeg", client.get("${f.base}/images/$jpeg/content").headers[HttpHeaders.ContentType])
            assertEquals("image/webp", client.get("${f.base}/images/$webp/content").headers[HttpHeaders.ContentType])
            assertEquals(listOf("$jpeg.jpg", "$webp.webp").sorted(), f.files().sorted())
        }

    @Test
    fun `an If-None-Match with the tag answers 304 without a body`() =
        withFixture { f ->
            val id = client.uploadImage(f.campaign, "a.png", ImageSamples.png(2)).imageId()
            val etag = client.get("${f.base}/images/$id/content").headers[HttpHeaders.ETag]!!
            val again = client.get("${f.base}/images/$id/content") { header(HttpHeaders.IfNoneMatch, etag) }
            assertEquals(HttpStatusCode.NotModified, again.status)
            assertEquals(0, again.bodyAsBytes().size)
            assertEquals(etag, again.headers[HttpHeaders.ETag])
            val other = client.get("${f.base}/images/$id/content") { header(HttpHeaders.IfNoneMatch, "\"zzz\"") }
            assertEquals(HttpStatusCode.OK, other.status)
        }

    @Test
    fun `the same content answers the existing image with 200 and its name unchanged`() =
        withFixture { f ->
            val first = client.uploadImage(f.campaign, "boceto.png", ImageSamples.png(3))
            val id = first.imageId()
            client.patch("${f.base}/images/$id") {
                contentType(ContentType.Application.Json)
                setBody("""{"name":"Taberna"}""")
            }
            val again = client.uploadImage(f.campaign, "otro.png", ImageSamples.png(3))
            assertEquals(HttpStatusCode.OK, again.status)
            val body = again.json()
            assertTrue(body.getValue("existing").jsonPrimitive.boolean)
            assertEquals(id, body.getValue("image").jsonObject.text("id"))
            assertEquals("Taberna", body.getValue("image").jsonObject.text("name"))
            assertEquals(1, client.get("${f.base}/images").jsonArray().size)
            assertEquals(1, f.files().size)
        }

    @Test
    fun `a file that is not an image is a 415 even when it is named png, and leaves nothing`() =
        withFixture { f ->
            val response = client.uploadImage(f.campaign, "falso.png", ImageSamples.pdf())
            assertEquals(HttpStatusCode.UnsupportedMediaType, response.status)
            assertEquals(unsupported, response.json().text("type"))
            assertEquals(emptyList(), client.get("${f.base}/images").jsonArray().toList())
            assertEquals(emptyList(), f.files())
        }

    @Test
    fun `exactly 10 MiB is accepted and one byte more is a 413 that leaves nothing`() =
        withFixture { f ->
            val limit = 10 * 1024 * 1024
            val over = client.uploadImage(f.campaign, "grande.png", ImageSamples.pngOfSize(limit + 1))
            assertEquals(HttpStatusCode.PayloadTooLarge, over.status)
            assertEquals(tooLarge, over.json().text("type"))
            assertEquals(emptyList(), client.get("${f.base}/images").jsonArray().toList())
            assertEquals(emptyList(), f.files())

            val exact = client.uploadImage(f.campaign, "justo.png", ImageSamples.pngOfSize(limit))
            assertEquals(HttpStatusCode.Created, exact.status)
            assertEquals(
                limit.toString(),
                exact
                    .json()
                    .getValue("image")
                    .jsonObject
                    .text("sizeBytes"),
            )
        }

    @Test
    fun `a body without the file part, or that is not multipart, is a 400`() =
        withFixture { f ->
            val wrongPart = client.uploadImage(f.campaign, "a.png", ImageSamples.png(4), partName = "imagen")
            assertEquals(HttpStatusCode.BadRequest, wrongPart.status)
            assertEquals("urn:suite-rol-5e:problem:validation-failed", wrongPart.json().text("type"))
            val notMultipart =
                client.post("${f.base}/images") {
                    contentType(ContentType.Application.Json)
                    setBody("{}")
                }
            assertEquals(HttpStatusCode.BadRequest, notMultipart.status)
            assertEquals(emptyList(), f.files())
        }

    @Test
    fun `the file name is only a label, never a path`() =
        withFixture { f ->
            val evil = client.uploadImage(f.campaign, "../../../etc/passwd.png", ImageSamples.png(5))
            assertEquals(HttpStatusCode.Created, evil.status)
            assertEquals(
                "passwd",
                evil
                    .json()
                    .getValue("image")
                    .jsonObject
                    .text("name"),
            )
            val windows = client.uploadImage(f.campaign, "C:\\\\Users\\\\dm\\\\retrato.jpeg", ImageSamples.jpeg(5))
            assertEquals(
                "retrato",
                windows
                    .json()
                    .getValue("image")
                    .jsonObject
                    .text("name"),
            )
            val nothing = client.uploadImage(f.campaign, ".png", ImageSamples.webp(5))
            assertEquals(
                "Imagen",
                nothing
                    .json()
                    .getValue("image")
                    .jsonObject
                    .text("name"),
            )
            val ids = listOf(evil, windows, nothing).map { it.imageId() }
            assertEquals(ids.map { "$it" }.sorted(), f.files().map { it.substringBeforeLast('.') }.sorted())
            assertFalse(f.dataDir.resolve("etc").exists())
        }

    @Test
    fun `the gallery lists the newest first and renames trim and validate`() =
        withFixture { f ->
            val first = client.uploadImage(f.campaign, "uno.png", ImageSamples.png(6)).imageId()
            val second = client.uploadImage(f.campaign, "dos.png", ImageSamples.png(7)).imageId()
            assertEquals(
                listOf(second, first),
                client.get("${f.base}/images").jsonArray().map { it.jsonObject.text("id") },
            )

            val renamed =
                client.patch("${f.base}/images/$first") {
                    contentType(ContentType.Application.Json)
                    setBody("""{"name":"  Nuevo nombre "}""")
                }
            assertEquals(HttpStatusCode.OK, renamed.status)
            assertEquals("Nuevo nombre", renamed.json().text("name"))
            assertEquals(
                "dos",
                client
                    .get("${f.base}/images")
                    .jsonArray()[0]
                    .jsonObject
                    .text("name"),
            )

            listOf("""{"name":"  "}""", """{"name":"${"x".repeat(121)}"}""", "{}").forEach { body ->
                val bad =
                    client.patch("${f.base}/images/$first") {
                        contentType(ContentType.Application.Json)
                        setBody(body)
                    }
                assertEquals(HttpStatusCode.BadRequest, bad.status, body)
                assertEquals("urn:suite-rol-5e:problem:validation-failed", bad.json().text("type"))
            }
            val unknown =
                client.patch("${f.base}/images/${Uuid.generateV7()}") {
                    contentType(ContentType.Application.Json)
                    setBody("""{"name":"X"}""")
                }
            assertEquals(HttpStatusCode.NotFound, unknown.status)
        }

    @Test
    fun `sets, replaces and removes the portrait of an NPC and of a PC, and says who uses each image`() =
        withFixture { f ->
            val shared = client.uploadImage(f.campaign, "compartida.png", ImageSamples.png(8)).imageId()
            val other = client.uploadImage(f.campaign, "otra.png", ImageSamples.png(9)).imageId()
            assertEquals(
                HttpStatusCode.NoContent,
                client.putPortrait("${f.base}/npcs/${f.elira}/portrait", shared).status,
            )
            val pcPath = "${f.base}/player-characters/${f.kael}/portrait"
            assertEquals(HttpStatusCode.NoContent, client.putPortrait(pcPath, shared).status)

            assertEquals(shared, client.get("${f.base}/npcs/${f.elira}").json().text("portraitImageId"))
            assertEquals(shared, client.get("${f.base}/player-characters/${f.kael}").json().text("portraitImageId"))
            assertEquals(
                shared,
                client
                    .get("${f.base}/npcs")
                    .jsonArray()
                    .single()
                    .jsonObject
                    .text("portraitImageId"),
            )
            assertEquals(
                shared,
                client
                    .get("${f.base}/player-characters")
                    .jsonArray()
                    .single()
                    .jsonObject
                    .text("portraitImageId"),
            )
            val gallery = client.get("${f.base}/images").jsonArray()
            val users =
                gallery
                    .first { it.jsonObject.text("id") == shared }
                    .jsonObject
                    .getValue("usedBy")
                    .jsonArray
            assertEquals(
                listOf("Elira" to "NPC", "Kael" to "PC"),
                users.map {
                    it.jsonObject.text("name") to
                        it.jsonObject.text("type")
                },
            )

            assertEquals(HttpStatusCode.NoContent, client.putPortrait(pcPath, other).status)
            assertEquals(other, client.get("${f.base}/player-characters/${f.kael}").json().text("portraitImageId"))
            assertEquals(HttpStatusCode.NoContent, client.delete("${f.base}/npcs/${f.elira}/portrait").status)
            assertNull(client.get("${f.base}/npcs/${f.elira}").json().portrait())
            assertEquals(HttpStatusCode.NoContent, client.delete("${f.base}/npcs/${f.elira}/portrait").status)
            assertEquals(other, client.get("${f.base}/player-characters/${f.kael}").json().text("portraitImageId"))
            assertEquals(HttpStatusCode.OK, client.get("${f.base}/images/$shared/content").status)
        }

    @Test
    fun `setting a portrait does not change what a rename of the NPC would`() =
        withFixture { f ->
            val before = f.composition.inCampaign(f.campaign) { it.npcs.get(f.elira).updatedAt }
            val image = client.uploadImage(f.campaign, "a.png", ImageSamples.png(10)).imageId()
            client.putPortrait("${f.base}/npcs/${f.elira}/portrait", image)
            assertEquals(before, f.composition.inCampaign(f.campaign) { it.npcs.get(f.elira).updatedAt })
        }

    @Test
    fun `a portrait needs an existing image of the same campaign and a valid body`() =
        withFixture { f ->
            val path = "${f.base}/npcs/${f.elira}/portrait"
            assertEquals(HttpStatusCode.NotFound, client.putPortrait(path, Uuid.generateV7().toString()).status)
            assertEquals(HttpStatusCode.BadRequest, client.putPortrait(path, "no-es-un-id").status)
            val empty =
                client.put(path) {
                    contentType(ContentType.Application.Json)
                    setBody("{}")
                }
            assertEquals(HttpStatusCode.BadRequest, empty.status)
            val image = client.uploadImage(f.campaign, "a.png", ImageSamples.png(11)).imageId()
            assertEquals(
                HttpStatusCode.NotFound,
                client.putPortrait("${f.base}/npcs/${Uuid.generateV7()}/portrait", image).status,
            )
            assertEquals(
                HttpStatusCode.NotFound,
                client.putPortrait("${f.base}/player-characters/${Uuid.generateV7()}/portrait", image).status,
            )
            assertEquals(HttpStatusCode.NotFound, client.delete("${f.base}/npcs/${Uuid.generateV7()}/portrait").status)
            assertEquals(
                HttpStatusCode.NotFound,
                client.delete("${f.base}/player-characters/${Uuid.generateV7()}/portrait").status,
            )
        }

    @Test
    fun `an image of another campaign cannot be used or read`() =
        withFixture { f ->
            val otherCampaign =
                f.composition.campaigns
                    .create("Otra", null)
                    .id
            val foreign = client.uploadImage(otherCampaign, "ajena.png", ImageSamples.png(12)).imageId()
            assertEquals(
                HttpStatusCode.NotFound,
                client.putPortrait("${f.base}/npcs/${f.elira}/portrait", foreign).status,
            )
            assertEquals(
                HttpStatusCode.NotFound,
                client.putPortrait("${f.base}/player-characters/${f.kael}/portrait", foreign).status,
            )
            assertEquals(HttpStatusCode.NotFound, client.get("${f.base}/images/$foreign/content").status)
            assertEquals(HttpStatusCode.NotFound, client.delete("${f.base}/images/$foreign").status)
            assertEquals(HttpStatusCode.OK, client.get("/api/campaigns/$otherCampaign/images/$foreign/content").status)
        }

    @Test
    fun `deleting an image clears every portrait that used it and its file`() =
        withFixture { f ->
            val id = client.uploadImage(f.campaign, "a.png", ImageSamples.png(13)).imageId()
            client.putPortrait("${f.base}/npcs/${f.elira}/portrait", id)
            client.putPortrait("${f.base}/player-characters/${f.kael}/portrait", id)
            assertEquals(listOf("$id.png"), f.files())

            assertEquals(HttpStatusCode.NoContent, client.delete("${f.base}/images/$id").status)
            assertEquals(emptyList(), f.files())
            assertEquals(emptyList(), client.get("${f.base}/images").jsonArray().toList())
            assertEquals(HttpStatusCode.NotFound, client.get("${f.base}/images/$id/content").status)
            assertNull(client.get("${f.base}/npcs/${f.elira}").json().portrait())
            assertNull(client.get("${f.base}/player-characters/${f.kael}").json().portrait())
            assertEquals(HttpStatusCode.NotFound, client.delete("${f.base}/images/$id").status)
            val again = client.uploadImage(f.campaign, "a.png", ImageSamples.png(13))
            assertEquals(HttpStatusCode.Created, again.status)
        }

    @Test
    fun `deleting an NPC keeps the image, which becomes unused`() =
        withFixture { f ->
            val id = client.uploadImage(f.campaign, "a.png", ImageSamples.png(14)).imageId()
            client.putPortrait("${f.base}/npcs/${f.elira}/portrait", id)
            assertEquals(HttpStatusCode.NoContent, client.delete("${f.base}/npcs/${f.elira}").status)
            val gallery = client.get("${f.base}/images").jsonArray()
            assertEquals(listOf(id), gallery.map { it.jsonObject.text("id") })
            assertEquals(JsonArray(emptyList()), gallery[0].jsonObject.getValue("usedBy"))
            assertEquals(HttpStatusCode.OK, client.get("${f.base}/images/$id/content").status)
        }

    private suspend fun HttpResponse.portraitOfSingle(member: String): String? =
        jsonArray()
            .single()
            .jsonObject
            .getValue(member)
            .jsonObject
            .portrait()

    @Test
    fun `the groups of the sheets carry the portrait of the NPCs and PCs they list`() =
        withFixture { f ->
            val image = client.uploadImage(f.campaign, "a.png", ImageSamples.png(15)).imageId()
            val port =
                f.composition.inCampaign(f.campaign) { services ->
                    val port =
                        services.locations
                            .create(NewLocation("Puerto"))
                            .location.id
                    services.links.addFrequents(f.elira, port)
                    services.links.addPcFrequents(f.kael, port)
                    services.links.setAttitude(f.elira, f.kael, AttitudeValue.TRUSTS, null)
                    port
                }
            client.putPortrait("${f.base}/npcs/${f.elira}/portrait", image)
            client.putPortrait("${f.base}/player-characters/${f.kael}/portrait", image)

            assertEquals(image, client.get("${f.base}/locations/$port/npcs").portraitOfSingle("npc"))
            assertEquals(image, client.get("${f.base}/locations/$port/player-characters").portraitOfSingle("pc"))
            assertEquals(image, client.get("${f.base}/npcs/${f.elira}/attitudes").portraitOfSingle("pc"))
            assertEquals(image, client.get("${f.base}/player-characters/${f.kael}/attitudes").portraitOfSingle("npc"))
        }

    @Test
    fun `an image is not an entity and search does not find it`() =
        withFixture { f ->
            client.uploadImage(f.campaign, "boceto-taberna.png", ImageSamples.png(16))
            val found = client.get("${f.base}/search?q=boceto")
            assertEquals(HttpStatusCode.OK, found.status)
            assertEquals(
                emptyList(),
                found
                    .json()
                    .getValue("results")
                    .jsonArray
                    .toList(),
            )
        }

    @Test
    fun `deleting a campaign deletes its images folder`() =
        withFixture { f ->
            client.uploadImage(f.campaign, "a.png", ImageSamples.png(17))
            assertTrue(f.imagesFolder.exists())
            f.composition.campaigns.delete(f.campaign, "Imágenes")
            assertFalse(f.imagesFolder.exists())
            assertFalse(f.imagesFolder.parent.exists())
        }

    @Test
    fun `unknown campaigns and malformed ids are 404`() =
        withFixture { f ->
            val unknown = Uuid.generateV7()
            assertEquals(HttpStatusCode.NotFound, client.get("/api/campaigns/$unknown/images").status)
            assertEquals(HttpStatusCode.NotFound, client.uploadImage(unknown, "a.png", ImageSamples.png(18)).status)
            assertEquals(HttpStatusCode.NotFound, client.get("${f.base}/images/no-es-un-id/content").status)
            assertEquals(HttpStatusCode.NotFound, client.get("${f.base}/images/${Uuid.generateV7()}/content").status)
        }
}
