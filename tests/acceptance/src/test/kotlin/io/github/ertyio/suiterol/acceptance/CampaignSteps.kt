// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.security.MessageDigest
import java.sql.DriverManager
import java.util.UUID
import kotlin.io.path.exists
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Steps of `campaigns.feature` (contracts: plan 004 §2.6). */
class CampaignSteps {
    private val fileHashes = mutableMapOf<String, String>()

    @Dado("que existe la campaña {string}")
    fun campaignExists(name: String) {
        createCampaign(name)
        assertEquals(201, world().status, "setup of campaign '$name' failed: ${world().body}")
    }

    @Dado("que existe la campaña {string} con la descripción {string}")
    fun campaignExistsWithDescription(
        name: String,
        description: String,
    ) {
        createCampaign(name, description)
        assertEquals(201, world().status, "setup of campaign '$name' failed: ${world().body}")
    }

    @Cuando("creo la campaña {string}")
    fun createCampaignNamed(name: String) = createCampaign(name)

    @Cuando("creo la campaña {string} con la descripción {string}")
    fun createCampaignWithDescription(
        name: String,
        description: String,
    ) = createCampaign(name, description)

    @Cuando("creo la campaña {string} con una descripción de {int} caracteres")
    fun createCampaignWithLongDescription(
        name: String,
        length: Int,
    ) = createCampaign(name, "d".repeat(length))

    @Cuando("intento crear un elemento de tipo {string} con el nombre {string}")
    fun createInvalidlyNamed(
        type: String,
        name: String,
    ) = createByType(type, name)

    @Cuando("intento crear un elemento de tipo {string} con un nombre de {int} caracteres")
    fun createWithLongName(
        type: String,
        length: Int,
    ) = createByType(type, "n".repeat(length))

    @Cuando("paso a la campaña {string}")
    fun switchCampaign(name: String) {
        world().campaignId(name)
        world().currentCampaign = name
    }

    @Cuando("consulto la lista de campañas")
    fun listCampaigns() = world().get("/api/campaigns")

    @Cuando("consulto la campaña {string}")
    fun getCampaign(name: String) = world().get("/api/campaigns/" + world().campaignId(name))

    @Cuando("abro la campaña {string}")
    fun openCampaign(name: String) {
        world().post("/api/campaigns/" + world().campaignId(name) + "/open")
        Thread.sleep(OPEN_TICK_MS)
    }

    @Cuando("renombro la campaña {string} como {string}")
    fun renameCampaign(
        name: String,
        newName: String,
    ) {
        val w = world()
        w.patch("/api/campaigns/" + w.campaignId(name), jsonObject("name" to newName))
        if (w.status == 200) {
            w.campaignIds[newName] = w.campaignIds.remove(name)!!
            if (w.currentCampaign == name) w.currentCampaign = newName
        }
    }

    @Cuando("cambio la descripción de la campaña {string} a {string}")
    fun changeDescription(
        name: String,
        description: String,
    ) = world().patch("/api/campaigns/" + world().campaignId(name), jsonObject("description" to description))

    @Cuando("elimino la campaña {string} confirmando {string}")
    fun deleteCampaign(
        name: String,
        confirmation: String,
    ) {
        val encoded = java.net.URLEncoder.encode(confirmation, Charsets.UTF_8)
        world().delete("/api/campaigns/" + world().campaignId(name) + "?confirmName=" + encoded)
    }

    @Cuando("elimino la campaña {string} sin indicar la confirmación")
    fun deleteCampaignWithoutConfirmation(name: String) = world().delete("/api/campaigns/" + world().campaignId(name))

    /** The `{campaignId}` placeholder of [path] is replaced by an id no campaign has. */
    @Cuando("hago una petición {string} a {string} con una campaña desconocida")
    fun requestWithUnknownCampaign(
        method: String,
        path: String,
    ) {
        val unknown = UUID.randomUUID().toString()
        val payload = if (method == "GET" || method == "DELETE") null else buildJsonObject { }
        world().request(HttpMethod.parse(method), path.replace("{campaignId}", unknown), payload)
    }

    /** The `{campaignId}` placeholder of [path] is replaced by text that is not a UUID. */
    @Cuando("hago una petición {string} a {string} con una campaña de identificador mal formado")
    fun requestWithMalformedCampaignId(
        method: String,
        path: String,
    ) {
        world().request(HttpMethod.parse(method), path.replace("{campaignId}", "x"), null)
    }

    @Dado("que la base de datos de la campaña {string} se creó con una versión más nueva de la aplicación")
    fun databaseIsNewer(name: String) {
        val file = databaseFile(name)
        assertTrue(file.exists(), "the campaign database $file does not exist")
        // Marks the file as written by a newer app: PRAGMA user_version above the app's schema version.
        // Needs the sqlite-jdbc driver on the acceptance runtime classpath (it comes with the persistence adapter).
        try {
            DriverManager.getConnection("jdbc:sqlite:$file").use { connection ->
                connection.createStatement().use { it.execute("PRAGMA user_version = $NEWER_VERSION") }
            }
        } catch (e: java.sql.SQLException) {
            error("cannot write PRAGMA user_version into $file (is sqlite-jdbc on the runtime classpath? T05): $e")
        }
        fileHashes[name] = sha256(file)
    }

    @Entonces("el fichero de base de datos de la campaña {string} no ha cambiado")
    fun databaseUnchanged(name: String) =
        assertEquals(fileHashes.getValue(name), sha256(databaseFile(name)), "the campaign database changed")

    @Entonces("existe la base de datos de la campaña {string}")
    fun databaseExists(name: String) {
        val file = databaseFile(name)
        assertTrue(file.exists(), "no campaign database at $file")
    }

    @Entonces("no existe la carpeta de la campaña {string}")
    fun folderIsGone(name: String) {
        val folder = databaseFile(name).parent
        assertTrue(!folder.exists(), "the folder $folder still exists")
    }

    @Entonces("la campaña {string} tiene la descripción {string}")
    fun campaignHasDescription(
        name: String,
        description: String,
    ) {
        val w = world()
        w.get("/api/campaigns")
        val campaigns = (w.json as kotlinx.serialization.json.JsonArray).map { it.jsonObject }
        val campaign = campaigns.first { it["name"]?.jsonPrimitive?.content == name }
        val actual = campaign["description"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content
        assertEquals(description, actual)
    }

    private fun createByType(
        type: String,
        name: String,
    ) {
        if (type == "campaña") {
            createCampaign(name)
        } else {
            val kind = Kind.ofSpanish(type)
            createEntity(kind, jsonObject("name" to name))
        }
    }

    private fun databaseFile(name: String) =
        world()
            .dataDir
            .resolve("campaigns")
            .resolve(world().campaignId(name))
            .resolve("campaign.db")

    private fun sha256(file: java.nio.file.Path): String =
        MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)).joinToString("") { "%02x".format(it) }

    private companion object {
        const val NEWER_VERSION = 1000
        const val OPEN_TICK_MS = 5L
    }
}
