// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import org.slf4j.LoggerFactory
import java.nio.file.Path
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val log = LoggerFactory.getLogger("io.github.ertyio.suiterol.api.Main")
    val config =
        try {
            resolveConfig(
                args = args.toList(),
                env = System.getenv(),
                os = OperatingSystem.fromName(System.getProperty("os.name")),
                homeDir = Path.of(System.getProperty("user.home")),
            )
        } catch (e: ConfigException) {
            System.err.println("suite-rol-5e: ${e.message}")
            exitProcess(2)
        }
    val info = loadAppInfo()
    val server = startServer(config, info)
    log.info(
        "{} {} listening on http://{}:{} (data: {})",
        info.name,
        info.version,
        config.host,
        server.port,
        config.dataDir,
    )
    Runtime.getRuntime().addShutdownHook(Thread { server.stop() })
    Thread.currentThread().join()
}
