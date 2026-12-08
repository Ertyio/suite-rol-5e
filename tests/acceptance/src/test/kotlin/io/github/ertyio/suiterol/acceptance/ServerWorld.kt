// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.github.ertyio.suiterol.api.AppConfig
import io.github.ertyio.suiterol.api.LOOPBACK_HOST
import io.github.ertyio.suiterol.api.RunningServer
import io.github.ertyio.suiterol.api.loadAppInfo
import io.github.ertyio.suiterol.api.startServer
import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.deleteRecursively

/**
 * Per-scenario state: a real server on a free port, a temporary data folder, an HTTP client and the
 * names the scenario has given to the campaigns, NPCs and locations it created (name -> id).
 */
class ServerWorld {
    private var server: RunningServer? = null
    private var dataDirectory: Path? = null
    private val client = HttpClient(CIO)

    var response: HttpResponse? = null
        private set
    var body: String = ""
        private set

    /** The raw bytes of the last response (images are binary). */
    var bodyBytes: ByteArray = ByteArray(0)
        private set

    /** Campaign name -> id of the campaigns created in this scenario. */
    val campaignIds = mutableMapOf<String, String>()

    /** Name of the campaign the steps work in (the last one created or switched to). */
    var currentCampaign: String? = null

    /** (campaign name, image name) -> image id, for the images the scenario uploaded (spec 012). */
    val imageIds = mutableMapOf<Pair<String, String>, String>()

    /** File name -> the bytes the scenario uploaded under that name (spec 012). */
    val uploadedFiles = mutableMapOf<String, ByteArray>()

    private val entityIds = mutableMapOf<Triple<String, String, String>, String>()

    /** The info the server is started with (read from the build resource). */
    private val buildInfo: AppInfo get() = loadAppInfo()

    /** The version the build must publish, read independently from the root `gradle.properties`. */
    val expectedVersion: String by lazy {
        val path = checkNotNull(System.getProperty(GRADLE_PROPERTIES_KEY)) { "$GRADLE_PROPERTIES_KEY not set" }
        val file = File(path)
        val properties = Properties().apply { file.reader().use { load(it) } }
        checkNotNull(properties.getProperty("version")) { "no version in $file" }
    }

    /** The temporary data folder of the server (campaign files live under `campaigns/<id>/`). */
    val dataDir: Path get() = checkNotNull(dataDirectory) { "server not started" }

    val status: Int get() = checkNotNull(response) { "no request made yet" }.status.value

    val json: JsonElement get() = Json.parseToJsonElement(body)

    fun start() {
        val dir = Files.createTempDirectory("suite-rol-5e-acceptance")
        dataDirectory = dir
        server = startServer(AppConfig(LOOPBACK_HOST, 0, dir, null), buildInfo)
        current = this
    }

    fun get(path: String) = request(HttpMethod.Get, path)

    fun post(
        path: String,
        payload: JsonElement? = null,
    ) = request(HttpMethod.Post, path, payload)

    fun patch(
        path: String,
        payload: JsonElement? = null,
    ) = request(HttpMethod.Patch, path, payload)

    fun put(
        path: String,
        payload: JsonElement? = null,
    ) = request(HttpMethod.Put, path, payload)

    fun delete(path: String) = request(HttpMethod.Delete, path)

    /** Uploads [bytes] as the multipart part `file` named [fileName] (spec 012, plan §2.4). */
    fun upload(
        path: String,
        fileName: String,
        bytes: ByteArray,
        mediaType: String,
    ) {
        val running = checkNotNull(server) { "server not started" }
        runBlocking {
            val res =
                client.request("http://$LOOPBACK_HOST:${running.port}$path") {
                    method = HttpMethod.Post
                    setBody(
                        MultiPartFormDataContent(
                            formData {
                                append(
                                    "file",
                                    bytes,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, mediaType)
                                        append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                                    },
                                )
                            },
                        ),
                    )
                }
            response = res
            bodyBytes = res.bodyAsBytes()
            body = res.bodyAsText()
        }
    }

    fun request(
        method: HttpMethod,
        path: String,
        payload: JsonElement? = null,
    ) {
        val running = checkNotNull(server) { "server not started" }
        runBlocking {
            val res =
                client.request("http://$LOOPBACK_HOST:${running.port}$path") {
                    this.method = method
                    if (payload != null) {
                        contentType(ContentType.Application.Json)
                        setBody(payload.toString())
                    }
                }
            response = res
            bodyBytes = res.bodyAsBytes()
            body = res.bodyAsText()
        }
    }

    /** The id of a campaign created in this scenario, by name (the current one when [name] is null). */
    fun campaignId(name: String? = currentCampaign): String =
        checkNotNull(campaignIds[checkNotNull(name) { "no current campaign" }]) {
            "no campaign named '$name' in this scenario"
        }

    /** `/api/campaigns/<current id>` followed by [segments]. */
    fun campaignPath(vararg segments: String): String {
        val suffix = segments.joinToString("") { "/$it" }
        return "/api/campaigns/" + campaignId() + suffix
    }

    /** Remembers an entity (`kind` is "npc" or "location") of a campaign under its display name. */
    fun remember(
        kind: String,
        entity: JsonObject,
        campaign: String = checkNotNull(currentCampaign),
    ) {
        entityIds[Triple(campaign, kind, display(entity))] = entity.getValue("id").jsonPrimitive.content
    }

    fun forget(
        kind: String,
        key: String,
        campaign: String = checkNotNull(currentCampaign),
    ) {
        entityIds.remove(Triple(campaign, kind, key))
    }

    /** The id of the entity remembered as [key] (its name, plus " (disambiguator)" if it has one). */
    fun entityId(
        kind: String,
        key: String,
        campaign: String = checkNotNull(currentCampaign),
    ): String = checkNotNull(entityIds[Triple(campaign, kind, key)]) { "no $kind '$key' in campaign '$campaign'" }

    @OptIn(kotlin.io.path.ExperimentalPathApi::class)
    fun stop() {
        client.close()
        server?.stop()
        dataDirectory?.deleteRecursively()
        if (current === this) current = null
    }

    companion object {
        /** The world of the running scenario; every step class shares it (there is no dependency injection). */
        @Volatile
        var current: ServerWorld? = null
            private set

        /** Display name of an entity JSON: its name followed by " (disambiguator)" when it has one. */
        fun display(entity: JsonObject): String {
            val name = entity.getValue("name").jsonPrimitive.content
            val disambiguator = entity["disambiguator"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content
            return if (disambiguator == null) name else "$name ($disambiguator)"
        }

        fun display(element: JsonElement): String = display(element.jsonObject)
    }
}

/** The world of the running scenario. */
fun world(): ServerWorld = checkNotNull(ServerWorld.current) { "the server is not running (see the 'Dado' step)" }

private const val GRADLE_PROPERTIES_KEY = "suiterol.gradleProperties"
