// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.io.path.exists
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.walk
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps that build a package, check it, import it and read the issues the server lists (routes: plan 013 §2.6).
 * The package to import is a map of path -> content: built from nothing, or from an exported package changed in
 * memory (edits are plain text replacements and fail when the text is not there, so a typo cannot pass silently).
 */
class PackageImportSteps {
    private val state get() = world().portability

    // --- Building the package ---

    @Dado("que preparo para importar el último paquete exportado")
    fun prepareLastExport() {
        state.toImport = PackageEntries(checkNotNull(state.exports.lastOrNull()) { "no package exported yet" })
    }

    @Dado("que preparo para importar un paquete sin ficheros")
    fun prepareEmpty() {
        state.toImport = PackageEntries()
    }

    @Dado("que el paquete a importar tiene el fichero {string}:")
    fun addFile(
        path: String,
        content: String,
    ) {
        state.toImport[path] = content.toByteArray(Charsets.UTF_8)
    }

    @Dado("que el paquete a importar tiene el fichero {string} con el contenido de la imagen {string}")
    fun addImage(
        path: String,
        image: String,
    ) {
        state.toImport[path] = TestFiles.forName(image)
    }

    @Dado("que el paquete a importar no tiene el fichero {string}")
    fun removeFile(path: String) {
        checkNotNull(state.toImport.remove(path)) { "the package to import has no '$path': ${state.toImport.keys}" }
    }

    @Dado("que en el fichero {string} del paquete a importar cambio {string} por {string}")
    fun replaceText(
        path: String,
        old: String,
        new: String,
    ) {
        val text = state.toImport.text(path)
        check(text.contains(old)) { "'$path' does not contain '$old':\n$text" }
        state.toImport[path] = text.replaceFirst(old, new).toByteArray(Charsets.UTF_8)
    }

    @Dado("que en la cabecera de {string} del paquete a importar añado la línea {string}")
    fun addHeaderLine(
        path: String,
        line: String,
    ) {
        val lines =
            state.toImport
                .text(path)
                .split("\n")
                .toMutableList()
        val end = lines.drop(1).indexOfFirst { it == "---" } + 1
        check(end > 0) { "'$path' has no header" }
        lines.add(end, line)
        state.toImport[path] = lines.joinToString("\n").toByteArray(Charsets.UTF_8)
    }

    @Dado("que al final del fichero {string} del paquete a importar añado la línea {string}")
    fun addLastLine(
        path: String,
        line: String,
    ) {
        state.toImport[path] =
            (state.toImport.text(path).trimEnd('\n') + "\n" + line + "\n").toByteArray(Charsets.UTF_8)
    }

    @Dado("que el paquete a importar tiene la entrada {string} con el texto {string}")
    fun addEntry(
        path: String,
        text: String,
    ) {
        state.toImport[path] = text.toByteArray(Charsets.UTF_8)
    }

    @Dado("que el contenido de {string} en el paquete a importar es un PDF")
    fun replaceWithPdf(path: String) {
        check(path in state.toImport) { "no '$path' in ${state.toImport.keys}" }
        state.toImport[path] = TestFiles.pdf(path)
    }

    @Dado("que el contenido de {string} en el paquete a importar es una imagen PNG de 10 MiB más un byte")
    fun replaceWithHugeImage(path: String) {
        check(path in state.toImport) { "no '$path' in ${state.toImport.keys}" }
        state.toImport[path] = TestFiles.oversized()
    }

    // --- Sending it ---

    @Cuando("compruebo el paquete")
    fun checkPackage() = send("/api/campaigns/import/check", buildZip(state.toImport), "paquete.zip")

    @Cuando("importo el paquete")
    fun importPackage() {
        send("/api/campaigns/import", buildZip(state.toImport), "paquete.zip")
        rememberImportedCampaign()
    }

    @Cuando("importo el último paquete exportado")
    fun importLastExport() {
        prepareLastExport()
        importPackage()
    }

    @Cuando("importo el fichero {string} que no es un zip")
    fun importNotAZip(fileName: String) =
        send("/api/campaigns/import", "esto no es un zip, solo notas".toByteArray(), fileName, "text/plain")

    /** Half of the bytes of a good package: a zip that is damaged. */
    @Cuando("importo el último paquete exportado, truncado a la mitad")
    fun importTruncated() {
        val bytes = buildZip(checkNotNull(state.exports.lastOrNull()) { "no package exported yet" })
        send("/api/campaigns/import", bytes.copyOf(bytes.size / 2), "paquete.zip")
    }

    /** The file takes the `id` of [other] (both files of the package to import must have one). */
    @Dado("que el fichero {string} del paquete a importar lleva el mismo id que {string}")
    fun sameId(
        path: String,
        other: String,
    ) {
        val idLine =
            state.toImport
                .text(other)
                .lines()
                .first { it.startsWith("id: ") }
        val ownLine =
            state.toImport
                .text(path)
                .lines()
                .first { it.startsWith("id: ") }
        replaceText(path, ownLine, idLine)
    }

    /** The element keeps its id in [target] (the import keeps ids), though the scenario never created it there. */
    @Dado("que el elemento borrado de tipo {string} {string} de la campaña {string} se recuerda también en {string}")
    fun rememberDeleted(
        type: String,
        key: String,
        source: String,
        target: String,
    ) {
        val w = world()
        val ref =
            buildJsonObject {
                put("id", w.entityId(typeKey(type), key, source))
                put("name", key)
            }
        w.remember(typeKey(type), ref, target)
    }

    @Cuando("importo un paquete que declara más de 1 GiB")
    fun importOversized() =
        world().postDeclaringLength("/api/campaigns/import", "multipart/form-data; boundary=suite", GIB + 1)

    @Cuando("compruebo un paquete que declara más de 1 GiB")
    fun checkOversized() =
        world().postDeclaringLength("/api/campaigns/import/check", "multipart/form-data; boundary=suite", GIB + 1)

    // --- What the server answers ---

    @Entonces("el problema dice {string}")
    fun problemSays(text: String) {
        val body = world().json.jsonObject
        val said = listOf("title", "detail").mapNotNull { body[it]?.jsonPrimitive?.content }
        assertTrue(text in said, "the problem says $said, not '$text'")
    }

    /** The answer lists a [list] (`errors` or `warnings`) issue of [file] with exactly [message]. */
    @Entonces("entre los {word} hay uno de {string} con el mensaje {string}")
    fun issueWithMessage(
        list: String,
        file: String,
        message: String,
    ) = assertTrue(
        issues(list).any {
            it.file == file && it.message == message
        },
        "no $list '$file': $message in ${issues(list)}",
    )

    @Entonces("entre los {word} hay uno de {string} que dice {string}")
    fun issueSaying(
        list: String,
        file: String,
        text: String,
    ) = assertTrue(
        issues(list).any {
            it.file == file && text in it.message
        },
        "no $list '$file' saying '$text' in ${issues(list)}",
    )

    /** The issue is on the line of the package to import that holds [snippet] (lines are counted in the whole file). */
    @Entonces("entre los {word} hay uno de {string} en la línea de {string} que dice {string}")
    fun issueOnLine(
        list: String,
        file: String,
        snippet: String,
        text: String,
    ) {
        val line = Document(state.toImport.text(file)).lineOf(snippet)
        val found = issues(list).any { it.file == file && it.line == line && text in it.message }
        assertTrue(found, "no $list '$file' line $line saying '$text' in ${issues(list)}")
    }

    @Entonces("entre los {word} hay uno de {string} en la línea de {string} con el mensaje {string}")
    fun issueOnLineExact(
        list: String,
        file: String,
        snippet: String,
        message: String,
    ) {
        val line = Document(state.toImport.text(file)).lineOf(snippet)
        val found = issues(list).any { it.file == file && it.line == line && it.message == message }
        assertTrue(found, "no $list '$file' line $line with '$message' in ${issues(list)}")
    }

    @Entonces("entre los {word} hay uno de {string} en la línea de {string}")
    fun issueOnLineOnly(
        list: String,
        file: String,
        snippet: String,
    ) {
        val line = Document(state.toImport.text(file)).lineOf(snippet)
        assertTrue(
            issues(list).any { it.file == file && it.line == line },
            "no $list '$file' line $line in ${issues(list)}",
        )
    }

    @Entonces("entre los {word} hay uno con el mensaje {string}")
    fun issueWithMessageAnywhere(
        list: String,
        message: String,
    ) = assertTrue(issues(list).any { it.message == message }, "no $list with '$message' in ${issues(list)}")

    @Entonces("entre los {word} hay uno de alguno de los ficheros {string}")
    fun issueInAny(
        list: String,
        files: String,
    ) {
        val wanted = files.split(";").map { it.trim() }
        assertTrue(issues(list).any { it.file in wanted }, "no $list of $wanted in ${issues(list)}")
    }

    @Entonces("entre los {word} no hay ninguno de {string}")
    fun noIssueOf(
        list: String,
        file: String,
    ) = assertTrue(issues(list).none { it.file == file }, "unexpected $list of '$file': ${issues(list)}")

    @Entonces("los {word} son de estos ficheros, sin importar el orden:")
    fun issuesAreOfFiles(
        list: String,
        table: io.cucumber.datatable.DataTable,
    ) = assertEquals(
        table.asList().filterNotNull().sorted(),
        issues(list)
            .map {
                it.file
            }.sorted(),
        "files of the $list: ${issues(list)}",
    )

    // --- Nothing is left behind ---

    @Entonces("no existe ninguna campaña que no sea del escenario")
    fun noExtraCampaign() {
        val w = world()
        w.keepingResponse {
            w.get("/api/campaigns")
            val names =
                w.json.jsonArray.map {
                    it.jsonObject
                        .getValue("name")
                        .jsonPrimitive.content
                }
            assertEquals(w.campaignIds.keys.sorted(), names.sorted(), "campaigns of the list")
        }
        val folders = w.dataDir.resolve("campaigns").let { if (it.exists()) it.listDirectoryEntries() else emptyList() }
        assertEquals(w.campaignIds.size, folders.size, "campaign folders: $folders")
    }

    @OptIn(kotlin.io.path.ExperimentalPathApi::class)
    @Entonces("no quedan ficheros temporales")
    fun noTemporaryFiles() {
        val tmp = world().dataDir.resolve("tmp")
        val left = if (tmp.exists()) tmp.walk().filter { it.isRegularFile() }.toList() else emptyList()
        assertTrue(left.isEmpty(), "temporary files left: $left")
    }

    // --- The imported campaign ---

    /** Both answers (the entity of each campaign) are the same JSON: ids, texts, links and times. */
    @Entonces("el elemento de tipo {string} {string} es igual en las campañas {string} y {string}")
    fun sameEntity(
        type: String,
        key: String,
        first: String,
        second: String,
    ) {
        val w = world()
        val pair =
            listOf(first, second).map { campaign ->
                read(typePath(type), w.entityId(typeKey(type), key, campaign), campaign)
            }
        assertEquals(pair[0], pair[1], "'$key' differs between '$first' and '$second'")
    }

    @Entonces("el elemento de tipo {string} {string} de la campaña {string} tiene un id nuevo UUID versión 7")
    fun newId(
        type: String,
        key: String,
        campaign: String,
    ) {
        val id = world().entityId(typeKey(type), key, campaign)
        assertEquals(
            7,
            java.util.UUID
                .fromString(id)
                .version(),
            "'$id' is not a version 7 UUID",
        )
    }

    @Entonces("las relaciones libres son las mismas en las campañas {string} y {string}")
    fun sameRelations(
        first: String,
        second: String,
    ) {
        val w = world()
        val lists = listOf(first, second).map { campaign -> relationsOf(campaign) }
        assertTrue(lists[0].isNotEmpty(), "the campaign '$first' has no free relations")
        assertEquals(lists[0], lists[1], "free relations of '$first' and '$second'")
        assertTrue(w.campaignIds.containsKey(second))
    }

    /** The typed links of the relations section (with their ids and ends) are the same in both campaigns (G04). */
    @Entonces("los vínculos fijos tienen los mismos ids en las campañas {string} y {string}")
    fun sameTypedLinks(
        first: String,
        second: String,
    ) {
        val lists = listOf(first, second).map { campaign -> typedLinksOf(campaign) }
        assertTrue(lists[0].isNotEmpty(), "the campaign '$first' has no typed links")
        assertEquals(lists[0], lists[1], "typed links of '$first' and '$second'")
    }

    @Entonces("la imagen {string} es la misma en las campañas {string} y {string}")
    fun sameImage(
        name: String,
        first: String,
        second: String,
    ) {
        val w = world()
        val ids = listOf(first, second).map { checkNotNull(w.imageIds[it to name]) { "no image '$name' in '$it'" } }
        assertEquals(ids[0], ids[1], "id of the image '$name'")
        val bytes =
            listOf(first, second).map { campaign ->
                w.keepingResponse {
                    w.get(
                        "/api/campaigns/${w.campaignId(
                            campaign,
                        )}/images/${w.imageIds.getValue(campaign to name)}/content",
                    )
                    w.bodyBytes
                }
            }
        assertContentEquals(bytes[0], bytes[1], "bytes of the image '$name'")
    }

    // --- Helpers ---

    private data class Issue(
        val file: String,
        val line: Int?,
        val message: String,
    )

    private fun issues(list: String): List<Issue> {
        val array =
            world()
                .json.jsonObject
                .getValue(list)
                .jsonArray
        return array.map {
            val issue = it.jsonObject
            Issue(
                issue.getValue("file").jsonPrimitive.content,
                issue["line"]
                    ?.takeIf { line ->
                        line !is kotlinx.serialization.json.JsonNull
                    }?.jsonPrimitive
                    ?.content
                    ?.toInt(),
                issue.getValue("message").jsonPrimitive.content,
            )
        }
    }

    private fun send(
        path: String,
        bytes: ByteArray,
        fileName: String,
        mediaType: String = "application/zip",
    ) {
        world().upload(path, fileName, bytes, mediaType)
        Thread.sleep(CLOCK_TICK_MS)
    }

    private fun read(
        resource: String,
        id: String,
        campaign: String,
    ): JsonElement {
        val w = world()
        return w.keepingResponse {
            w.get("/api/campaigns/${w.campaignId(campaign)}/$resource/$id")
            assertEquals(200, w.status, "reading $resource/$id of '$campaign': ${w.body}")
            w.json
        }
    }

    /** `kind linkId source -> target` of every typed link with an id in the relations section of [campaign]. */
    private fun typedLinksOf(campaign: String): List<String> {
        val w = world()
        return w.keepingResponse {
            w.get("/api/campaigns/${w.campaignId(campaign)}/relations")
            assertEquals(200, w.status, w.body)
            w.json.jsonArray
                .flatMap { row -> row.jsonObject.getValue("typed").jsonArray }
                .map { it.jsonObject }
                .mapNotNull { link ->
                    val id =
                        link["linkId"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content ?: return@mapNotNull null
                    val source =
                        link
                            .getValue("source")
                            .jsonObject
                            .getValue("id")
                            .jsonPrimitive.content
                    val target =
                        link
                            .getValue("target")
                            .jsonObject
                            .getValue("id")
                            .jsonPrimitive.content
                    "${link.getValue("kind").jsonPrimitive.content} $id $source -> $target"
                }.distinct()
                .sorted()
        }
    }

    private fun relationsOf(campaign: String): List<JsonElement> {
        val w = world()
        return w.keepingResponse {
            w.get("/api/campaigns/${w.campaignId(campaign)}/relations")
            assertEquals(200, w.status, w.body)
            w.json.jsonArray.mapNotNull { it.jsonObject["relation"] }.filterNot { it is JsonNull }.sortedBy {
                it.jsonObject
                    .getValue(
                        "id",
                    ).toString()
            }
        }
    }

    /** After an import that answered 201: the new campaign and everything in it is known to the other steps. */
    private fun rememberImportedCampaign() {
        val w = world()
        if (w.status != CREATED) return
        val campaign =
            w.json.jsonObject
                .getValue("campaign")
                .jsonObject
        val name = campaign.getValue("name").jsonPrimitive.content
        w.campaignIds[name] = campaign.getValue("id").jsonPrimitive.content
        w.keepingResponse {
            for (kind in Kind.entries) {
                // Until the route of the objects exists (spec 016 T02), a campaign has none to remember.
                if (kind == Kind.ITEM && itemsRouteIsMissing(name)) continue
                remember(kind.path, kind.key, name) {
                    if (kind ==
                        Kind.LOCATION
                    ) {
                        flatten(it)
                    } else {
                        it.jsonArray.toList()
                    }
                }
            }
            remember("information", INFORMATION_KEY, name) { rows ->
                rows.jsonArray.map { row ->
                    buildJsonObject {
                        put("id", row.jsonObject.getValue("id"))
                        put("name", row.jsonObject.getValue("displayName"))
                    }
                }
            }
            w.get("/api/campaigns/${w.campaignId(name)}/images")
            for (image in w.json.jsonArray) {
                w.imageIds[
                    name to
                        image.jsonObject
                            .getValue("name")
                            .jsonPrimitive.content,
                ] =
                    image.jsonObject
                        .getValue("id")
                        .jsonPrimitive.content
            }
        }
    }

    private fun itemsRouteIsMissing(campaign: String): Boolean {
        val w = world()
        w.get("/api/campaigns/${w.campaignId(campaign)}/${Kind.ITEM.path}")
        return w.status == NOT_FOUND
    }

    private fun remember(
        resource: String,
        key: String,
        campaign: String,
        rows: (JsonElement) -> List<JsonElement>,
    ) {
        val w = world()
        w.get("/api/campaigns/${w.campaignId(campaign)}/$resource")
        check(w.status == OK) { "GET $resource answered ${w.status}" }
        for (row in rows(w.json)) w.remember(key, row.jsonObject, campaign)
    }

    private fun flatten(tree: JsonElement): List<JsonElement> =
        tree.jsonArray.flatMap { node -> listOf(node) + flatten(node.jsonObject.getValue("children")) }

    private companion object {
        const val CLOCK_TICK_MS = 5L
        const val CREATED = 201
        const val OK = 200
        const val NOT_FOUND = 404
        const val GIB = 1_073_741_824L
    }
}
