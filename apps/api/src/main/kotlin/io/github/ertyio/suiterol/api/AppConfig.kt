// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import java.nio.file.Path

const val APP_DIR_NAME = "suite-rol-5e"
const val DEFAULT_PORT = 4815
const val MAX_PORT = 65535
const val LOOPBACK_HOST = "127.0.0.1"

const val ENV_PORT = "SUITE_ROL_5E_PORT"
const val ENV_DATA_DIR = "SUITE_ROL_5E_DATA_DIR"
const val ENV_WEB_DIR = "SUITE_ROL_5E_WEB_DIR"

enum class OperatingSystem {
    LINUX,
    WINDOWS,
    MACOS,
    ;

    companion object {
        /** Maps the `os.name` system property; anything not Windows or macOS is treated as Linux. */
        fun fromName(osName: String): OperatingSystem {
            val name = osName.lowercase()
            return when {
                name.startsWith("windows") -> WINDOWS
                name.startsWith("mac") || name.startsWith("darwin") -> MACOS
                else -> LINUX
            }
        }
    }
}

data class AppConfig(
    val host: String,
    val port: Int,
    val dataDir: Path,
    val webDir: Path?,
)

class ConfigException(
    message: String,
) : IllegalArgumentException(message)

/**
 * Resolves the configuration (FR-007, FR-008, TD-03, TD-11). Pure: the command line, the
 * environment, the OS and the home folder are injected.
 * Precedence per setting: flag, then environment variable, then default.
 */
fun resolveConfig(
    args: List<String>,
    env: Map<String, String>,
    os: OperatingSystem,
    homeDir: Path,
): AppConfig {
    val flags = parseFlags(args)
    val port = (flags["port"] ?: env.nonBlank(ENV_PORT))?.let(::parsePort) ?: DEFAULT_PORT
    val dataDir =
        (flags["data-dir"] ?: env.nonBlank(ENV_DATA_DIR))?.let { Path.of(it) }
            ?: defaultDataDir(os, env, homeDir)
    val webDir = (flags["web-dir"] ?: env.nonBlank(ENV_WEB_DIR))?.let { Path.of(it) }
    return AppConfig(LOOPBACK_HOST, port, dataDir, webDir)
}

/** OS data folder convention (TD-11). */
fun defaultDataDir(
    os: OperatingSystem,
    env: Map<String, String>,
    homeDir: Path,
): Path =
    when (os) {
        OperatingSystem.LINUX -> {
            (env.nonBlank("XDG_DATA_HOME")?.let { Path.of(it) } ?: homeDir.resolve(".local").resolve("share"))
                .resolve(APP_DIR_NAME)
        }

        OperatingSystem.WINDOWS -> {
            (env.nonBlank("APPDATA")?.let { Path.of(it) } ?: homeDir.resolve("AppData").resolve("Roaming"))
                .resolve(APP_DIR_NAME)
        }

        OperatingSystem.MACOS -> {
            homeDir.resolve("Library").resolve("Application Support").resolve(APP_DIR_NAME)
        }
    }

private val KNOWN_FLAGS = setOf("port", "data-dir", "web-dir")

private fun Map<String, String>.nonBlank(key: String): String? = this[key]?.takeIf { it.isNotBlank() }

private fun parsePort(text: String): Int {
    val port = text.trim().toIntOrNull()
    if (port == null || port !in 0..MAX_PORT) throw ConfigException("Invalid port: '$text' (expected 0-65535)")
    return port
}

/** Accepts `--name value` and `--name=value`. */
private fun parseFlags(args: List<String>): Map<String, String> {
    val result = mutableMapOf<String, String>()
    var i = 0
    while (i < args.size) {
        val body = args[i].removePrefix("--")
        val name = body.substringBefore('=')
        if (!args[i].startsWith("--") || name !in KNOWN_FLAGS) throw ConfigException("Unknown option: '${args[i]}'")
        val inline = body.takeIf { '=' in it }?.substringAfter('=')
        result[name] = inline ?: (args.getOrNull(++i) ?: throw ConfigException("Option '--$name' needs a value"))
        i++
    }
    return result
}
