// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.defaultForFilePath
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import java.nio.file.Files
import java.nio.file.Path

private const val INDEX = "index.html"
private const val CLASSPATH_WEB = "web"

/** Where the built frontend comes from: a folder (`webDir`) or the classpath folder `web/`. */
fun interface WebSource {
    /** Bytes of the file at the relative `path`, or null when it does not exist. */
    fun read(path: String): ByteArray?
}

private class FolderSource(
    root: Path,
) : WebSource {
    private val root = root.toAbsolutePath().normalize()

    override fun read(path: String): ByteArray? {
        val file = root.resolve(path).normalize()
        return file.takeIf { it.startsWith(root) && Files.isRegularFile(it) }?.let(Files::readAllBytes)
    }
}

private class ClasspathSource : WebSource {
    override fun read(path: String): ByteArray? {
        if (path.split('/').any { it == ".." }) return null
        val name = "$CLASSPATH_WEB/$path"
        return ClasspathSource::class.java.classLoader
            .getResourceAsStream(name)
            ?.use { it.readAllBytes() }
    }
}

/** `webDir` when configured, otherwise the classpath `web/` when it holds an `index.html`; null means API only. */
fun resolveWebSource(webDir: Path?): WebSource? =
    when {
        webDir != null -> FolderSource(webDir).takeIf { it.read(INDEX) != null }
        else -> ClasspathSource().takeIf { it.read(INDEX) != null }
    }

/**
 * Serves the frontend (FR-009): an existing file is returned as is; any other non-`/api` path
 * gets `index.html` so client-side routes load the app. Unknown paths under `/api` stay a 404
 * (rendered as Problem Details by the status pages plugin).
 */
fun Route.staticWebRoutes(source: WebSource) {
    get("{path...}") {
        val path =
            call.parameters
                .getAll("path")
                .orEmpty()
                .joinToString("/")
        val isApi = path == "api" || path.startsWith("api/")
        val exact = if (isApi || path.isEmpty()) null else source.read(path)
        val file =
            when {
                isApi -> null
                exact != null -> path to exact
                else -> source.read(INDEX)?.let { INDEX to it }
            }
        if (file == null) {
            call.respond(HttpStatusCode.NotFound)
        } else {
            call.respondBytes(file.second, ContentType.defaultForFilePath(file.first))
        }
    }
}
