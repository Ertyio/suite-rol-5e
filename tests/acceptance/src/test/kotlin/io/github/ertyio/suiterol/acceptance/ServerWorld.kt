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
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.deleteRecursively

/** Per-scenario state: a real server on a free port, a temporary data folder and an HTTP client. */
class ServerWorld {
    private var server: RunningServer? = null
    private var dataDir: Path? = null
    private val client = HttpClient(CIO)

    var response: HttpResponse? = null
        private set
    var body: String = ""
        private set

    /** The version the build produced, read from the same resource the server reads. */
    val buildInfo: AppInfo get() = loadAppInfo()

    fun start() {
        val dir = Files.createTempDirectory("suite-rol-5e-acceptance")
        dataDir = dir
        server = startServer(AppConfig(LOOPBACK_HOST, 0, dir, null), buildInfo)
    }

    fun get(path: String) {
        val running = checkNotNull(server) { "server not started" }
        runBlocking {
            val res = client.get("http://$LOOPBACK_HOST:${running.port}$path")
            response = res
            body = res.bodyAsText()
        }
    }

    @OptIn(kotlin.io.path.ExperimentalPathApi::class)
    fun stop() {
        client.close()
        server?.stop()
        dataDir?.deleteRecursively()
    }
}
