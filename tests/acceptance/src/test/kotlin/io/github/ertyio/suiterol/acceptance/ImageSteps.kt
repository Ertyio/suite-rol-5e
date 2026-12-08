// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `images.feature` (contracts: plan 012 §2.4). Files are built from bytes by [TestFiles]; the extension of
 * the file name chooses the content, so "elira.webp" is a WebP and "mapa.pdf" is a PDF. An image is called in the
 * scenarios by its name (the file name without extension), like the web shows it.
 */
class ImageSteps {
    @Dado("que existe la imagen {string}")
    fun imageExists(fileName: String) {
        uploadFile(fileName, TestFiles.forName(fileName))
        assertEquals(201, world().status, "setup of the image '$fileName' failed: ${world().body}")
    }

    @Cuando("subo el fichero {string}")
    fun uploadNamed(fileName: String) = uploadFile(fileName, TestFiles.forName(fileName))

    /** The bytes are those of the file the scenario already uploaded as [sameAs]. */
    @Cuando("subo el fichero {string} con el contenido de {string}")
    fun uploadSameContent(
        fileName: String,
        sameAs: String,
    ) = uploadFile(fileName, checkNotNull(world().uploadedFiles[sameAs]) { "no file '$sameAs' uploaded yet" })

    /** The name says image, the bytes say PDF. */
    @Cuando("subo el fichero {string} que en realidad es un PDF")
    fun uploadFakeImage(fileName: String) = uploadFile(fileName, TestFiles.pdf(fileName))

    /** The name says anything, the bytes say PNG. */
    @Cuando("subo el fichero {string} que en realidad es un PNG")
    fun uploadDisguisedPng(fileName: String) = uploadFile(fileName, TestFiles.png(fileName))

    @Cuando("subo el fichero {string} de 10 MiB más un byte")
    fun uploadOversized(fileName: String) = uploadFile(fileName, TestFiles.oversized())

    @Cuando("subo un fichero PNG con un nombre de {int} caracteres sin la extensión")
    fun uploadLongName(length: Int) = uploadNamed("n".repeat(length) + ".png")

    @Cuando("consulto la galería de imágenes")
    fun gallery() = world().get(world().campaignPath("images"))

    @Cuando("consulto el contenido de la imagen {string}")
    fun content(name: String) = world().get(contentPath(name))

    @Cuando("consulto el contenido de la imagen {string} de la campaña {string} desde la campaña actual")
    fun contentOfOtherCampaign(
        name: String,
        campaign: String,
    ) = world().get(contentPath(name, campaign))

    @Cuando("consulto el contenido de una imagen desconocida")
    fun unknownContent() = world().get(world().campaignPath("images", randomId(), "content"))

    @Cuando("consulto la entidad de la imagen {string} por su id")
    fun imageAsEntity(name: String) = world().get(world().campaignPath("entities", imageId(name)))

    @Cuando("renombro la imagen {string} como {string}")
    fun rename(
        name: String,
        newName: String,
    ) {
        val w = world()
        w.patch(w.campaignPath("images", imageId(name)), jsonObject("name" to newName))
        if (w.status == 200) {
            val campaign = checkNotNull(w.currentCampaign)
            w.imageIds.remove(campaign to name)
            w.imageIds[
                campaign to
                    w.json.jsonObject
                        .getValue("name")
                        .jsonPrimitive.content,
            ] =
                w.json.jsonObject
                    .getValue("id")
                    .jsonPrimitive.content
        }
    }

    @Cuando("renombro la imagen {string} como {string} rodeado de espacios")
    fun renamePadded(
        name: String,
        newName: String,
    ) = rename(name, "  $newName  ")

    @Cuando("intento renombrar la imagen {string} con un nombre de {int} espacios")
    fun renameBlank(
        name: String,
        count: Int,
    ) = world().patch(world().campaignPath("images", imageId(name)), jsonObject("name" to " ".repeat(count)))

    @Cuando("intento renombrar la imagen {string} con un nombre de {int} caracteres")
    fun renameTooLong(
        name: String,
        length: Int,
    ) = world().patch(world().campaignPath("images", imageId(name)), jsonObject("name" to "n".repeat(length)))

    @Cuando("elimino la imagen {string}")
    fun delete(name: String) = world().delete(world().campaignPath("images", imageId(name)))

    @Cuando("elimino la imagen {string} de la campaña {string} desde la campaña actual")
    fun deleteOfOtherCampaign(
        name: String,
        campaign: String,
    ) = world().delete(world().campaignPath("images", imageId(name, campaign)))

    @Cuando("elimino una imagen desconocida")
    fun deleteUnknown() = world().delete(world().campaignPath("images", randomId()))

    @Entonces("el campo {string} de la respuesta es el tamaño del fichero {string}")
    fun sizeIs(
        path: String,
        fileName: String,
    ) {
        val size = checkNotNull(world().uploadedFiles[fileName]) { "no file '$fileName' uploaded" }.size
        assertEquals(size.toString(), fieldAt(path), "field '$path'; body: ${world().body}")
    }

    @Entonces("el campo {string} de la respuesta es el identificador de la imagen {string}")
    fun idIs(
        path: String,
        name: String,
    ) = assertEquals(imageId(name), fieldAt(path), "field '$path'; body: ${world().body}")

    @Entonces("el campo {string} de la respuesta es una fecha")
    fun fieldIsInstant(path: String) {
        val value = fieldAt(path)
        assertTrue(runCatching { java.time.Instant.parse(value) }.isSuccess, "'$value' is not an instant")
    }

    @Entonces("el campo {string} de la respuesta tiene {int} caracteres")
    fun fieldHasLength(
        path: String,
        length: Int,
    ) = assertEquals(length, fieldAt(path).length, "length of '$path'; body: ${world().body}")

    @Entonces("la respuesta tiene el tipo de contenido {string}")
    fun contentTypeIs(expected: String) {
        val actual =
            world()
                .response
                ?.headers
                ?.get("Content-Type")
                .orEmpty()
        assertTrue(actual.startsWith(expected), "content type was '$actual', expected '$expected'")
    }

    @Entonces("la respuesta tiene la cabecera {string} con el valor {string}")
    fun headerIs(
        header: String,
        expected: String,
    ) = assertEquals(expected, world().response?.headers?.get(header), "header $header")

    @Entonces("el contenido de la respuesta es el del fichero {string}")
    fun bytesAre(fileName: String) =
        assertContentEquals(
            checkNotNull(world().uploadedFiles[fileName]) { "no file '$fileName' uploaded" },
            world().bodyBytes,
            "bytes of the image",
        )

    @Entonces("la carpeta de imágenes de la campaña tiene {int} ficheros")
    fun folderHasFiles(count: Int) {
        val folder =
            world()
                .dataDir
                .resolve("campaigns")
                .resolve(world().campaignId())
                .resolve("images")
        val files = if (folder.exists()) folder.listDirectoryEntries() else emptyList()
        assertEquals(count, files.size, "files in $folder: $files")
    }

    @Entonces("la galería tiene {int} imágenes llamadas {string}")
    fun galleryHasNamed(
        count: Int,
        name: String,
    ) = assertEquals(count, images().count { it.jsonObject.name() == name }, "images named '$name' in ${world().body}")

    /** [users] is `;`-separated, each `<name> (PNJ|PJ)`, in the order of the answer (alphabetical, plan §9). */
    @Entonces("la imagen {string} de la galería es usada, en este orden, por {string}")
    fun usedBy(
        name: String,
        users: String,
    ) {
        val wanted = users.split(";").map { it.trim() }
        assertEquals(wanted, usersOf(name), "users of '$name' in ${world().body}")
    }

    @Entonces("la imagen {string} de la galería no es usada por nadie")
    fun unused(name: String) = assertEquals(emptyList(), usersOf(name), "users of '$name' in ${world().body}")

    @Entonces("la imagen {string} de la galería tiene el formato {string}")
    fun formatOf(
        name: String,
        format: String,
    ) = assertEquals(format, galleryImage(name).getValue("format").jsonPrimitive.content)

    private fun uploadFile(
        fileName: String,
        bytes: ByteArray,
    ) {
        val w = world()
        w.uploadedFiles[fileName] = bytes
        w.upload(w.campaignPath("images"), fileName, bytes, TestFiles.mediaTypeOf(fileName))
        if (w.status == 200 || w.status == 201) {
            val image =
                w.json.jsonObject
                    .getValue("image")
                    .jsonObject
            w.imageIds[checkNotNull(w.currentCampaign) to image.name()] = image.getValue("id").jsonPrimitive.content
        }
        // Two uploads in the same millisecond would not have a "newest first".
        Thread.sleep(CLOCK_TICK_MS)
    }

    private fun contentPath(
        name: String,
        campaign: String? = null,
    ) = world().campaignPath("images", imageId(name, campaign ?: world().currentCampaign), "content")

    private fun imageId(
        name: String,
        campaign: String? = world().currentCampaign,
    ): String =
        checkNotNull(world().imageIds[checkNotNull(campaign) to name]) {
            "no image '$name' in campaign '$campaign' in this scenario"
        }

    private fun fieldAt(path: String): String {
        var current: kotlinx.serialization.json.JsonElement = world().json
        for (part in path.split(".")) current = current.jsonObject.getValue(part)
        return current.jsonPrimitive.content
    }

    private fun images(): JsonArray = world().json.jsonArray

    private fun galleryImage(name: String): JsonObject =
        assertNotNull(
            images().map { it.jsonObject }.firstOrNull { it.name() == name },
            "no image '$name' in ${world().body}",
        )

    private fun usersOf(name: String): List<String> =
        galleryImage(name).getValue("usedBy").jsonArray.map {
            val user = it.jsonObject
            val kind = if (user.getValue("type").jsonPrimitive.content == "NPC") "PNJ" else "PJ"
            "${user.name()} ($kind)"
        }

    private fun JsonObject.name() = getValue("name").jsonPrimitive.content

    private companion object {
        const val CLOCK_TICK_MS = 5L
    }
}
