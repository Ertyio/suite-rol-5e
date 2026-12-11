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
import java.net.Socket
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

    /** The status of a request the client could not make itself (see [postDeclaringLength]); null otherwise. */
    private var rawStatus: Int? = null

    /** The `Content-Type` of a request made by [postDeclaringLength]; null otherwise. */
    private var rawContentType: String? = null

    val status: Int get() = rawStatus ?: checkNotNull(response) { "no request made yet" }.status.value

    /** The `Content-Type` of the last answer, raw or not; empty when it has none. */
    val answerContentType: String get() =
        if (rawStatus != null) rawContentType.orEmpty() else response?.headers?.get("Content-Type").orEmpty()

    /** State of the portability scenarios (spec 013). */
    val portability = PortabilityState()

    /** The port of the running server. */
    val port: Int get() = checkNotNull(server) { "server not started" }.port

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
        rawStatus = null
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
        rawStatus = null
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

    /**
     * Posts only the headers of a request whose `Content-Length` is [length] and never sends the body: the server
     * must answer before reading it (spec 013 FR-021). The answer replaces [status], [body] and [bodyBytes].
     */
    fun postDeclaringLength(
        path: String,
        contentType: String,
        length: Long,
    ) {
        Socket(LOOPBACK_HOST, port).use { socket ->
            socket.soTimeout = RAW_TIMEOUT_MS
            val head =
                "POST $path HTTP/1.1\r\nHost: $LOOPBACK_HOST\r\nContent-Type: $contentType\r\n" +
                    "Content-Length: $length\r\nConnection: close\r\n\r\n"
            socket.getOutputStream().apply {
                write(head.toByteArray(Charsets.US_ASCII))
                flush()
            }
            // The body is never sent: close our side so a server that answers early also closes the connection.
            socket.shutdownOutput()
            val answer =
                try {
                    socket.getInputStream().readBytes()
                } catch (e: java.net.SocketTimeoutException) {
                    throw AssertionError("the server did not answer $path before reading the body of $length bytes", e)
                }
            val split = String(answer, Charsets.ISO_8859_1).indexOf("\r\n\r\n")
            val headers = String(answer, 0, split, Charsets.ISO_8859_1)
            rawStatus =
                headers
                    .lineSequence()
                    .first()
                    .split(" ")[1]
                    .toInt()
            rawContentType =
                headers
                    .lineSequence()
                    .firstOrNull { it.startsWith("Content-Type:", ignoreCase = true) }
                    ?.substringAfter(':')
                    ?.trim()
            val payload = answer.copyOfRange(split + 4, answer.size)
            bodyBytes = if (headers.contains("chunked", ignoreCase = true)) dechunk(payload) else payload
            body = String(bodyBytes, Charsets.UTF_8)
        }
    }

    /** Runs [block] (it may make requests) and leaves the last response as it was. */
    fun <T> keepingResponse(block: () -> T): T {
        val savedResponse = response
        val savedBody = body
        val savedBytes = bodyBytes
        val savedRaw = rawStatus
        val savedRawType = rawContentType
        try {
            return block()
        } finally {
            response = savedResponse
            body = savedBody
            bodyBytes = savedBytes
            rawStatus = savedRaw
            rawContentType = savedRawType
        }
    }

    private fun dechunk(payload: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        var offset = 0
        while (offset < payload.size) {
            val lineEnd = String(payload, offset, payload.size - offset, Charsets.ISO_8859_1).indexOf("\r\n")
            val size = String(payload, offset, lineEnd, Charsets.ISO_8859_1).trim().toInt(HEX_RADIX)
            if (size == 0) break
            out.write(payload, offset + lineEnd + 2, size)
            offset += lineEnd + 2 + size + 2
        }
        return out.toByteArray()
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
        /**
         * The world of the running scenario; every step class shares it (there is no dependency injection). One per
         * thread: Cucumber runs scenarios in parallel, each wholly on one thread (junit-platform.properties).
         */
        private val currentWorld = ThreadLocal<ServerWorld?>()

        var current: ServerWorld?
            get() = currentWorld.get()
            private set(value) = if (value == null) currentWorld.remove() else currentWorld.set(value)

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
private const val RAW_TIMEOUT_MS = 10_000
private const val HEX_RADIX = 16
