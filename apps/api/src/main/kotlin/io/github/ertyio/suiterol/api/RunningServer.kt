// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.ktor.server.engine.EmbeddedServer

/** A started server; `port` is the real bound port (useful when the config asked for port 0). */
class RunningServer internal constructor(
    val port: Int,
    private val server: EmbeddedServer<*, *>,
    private val composition: AutoCloseable,
) {
    fun stop() {
        server.stop(gracePeriodMillis = 100, timeoutMillis = 1_000)
        composition.close()
    }
}
