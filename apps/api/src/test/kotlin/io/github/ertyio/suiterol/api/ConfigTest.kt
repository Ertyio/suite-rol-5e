// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ConfigTest {
    private val home = Path.of("/home/u")

    private fun resolve(
        args: List<String> = emptyList(),
        env: Map<String, String> = emptyMap(),
        os: OperatingSystem = OperatingSystem.LINUX,
    ) = resolveConfig(args, env, os, home)

    @Test
    fun defaultsAreLoopbackPort4815AndOsFolder() {
        val c = resolve()
        assertEquals("127.0.0.1", c.host)
        assertEquals(4815, c.port)
        assertEquals(Path.of("/home/u/.local/share/suite-rol-5e"), c.dataDir)
        assertNull(c.webDir)
    }

    @Test
    fun portFromEnvironment() = assertEquals(5000, resolve(env = mapOf(ENV_PORT to "5000")).port)

    @Test
    fun portFlagBeatsEnvironment() {
        val c = resolve(args = listOf("--port", "6000"), env = mapOf(ENV_PORT to "5000"))
        assertEquals(6000, c.port)
    }

    @Test
    fun portFlagWithEquals() = assertEquals(6001, resolve(args = listOf("--port=6001")).port)

    @Test
    fun portZeroAndMaxAreAccepted() {
        assertEquals(0, resolve(args = listOf("--port", "0")).port)
        assertEquals(65535, resolve(args = listOf("--port", "65535")).port)
    }

    @Test
    fun blankEnvironmentPortFallsBackToDefault() = assertEquals(4815, resolve(env = mapOf(ENV_PORT to "  ")).port)

    @Test
    fun invalidPortsAreRejected() {
        for (bad in listOf("abc", "-1", "65536", "")) {
            assertFailsWith<ConfigException>(bad) { resolve(args = listOf("--port", bad)) }
        }
        assertFailsWith<ConfigException> { resolve(env = mapOf(ENV_PORT to "x")) }
    }

    @Test
    fun dataDirPrecedence() {
        val env = mapOf(ENV_DATA_DIR to "/env/data")
        assertEquals(Path.of("/env/data"), resolve(env = env).dataDir)
        assertEquals(Path.of("/flag/data"), resolve(args = listOf("--data-dir", "/flag/data"), env = env).dataDir)
        assertEquals(Path.of("/flag/eq"), resolve(args = listOf("--data-dir=/flag/eq")).dataDir)
    }

    @Test
    fun blankEnvironmentDataDirFallsBackToOsConvention() =
        assertEquals(
            Path.of("/home/u/.local/share/suite-rol-5e"),
            resolve(env = mapOf(ENV_DATA_DIR to "")).dataDir,
        )

    @Test
    fun webDirFromFlagThenEnvironment() {
        assertEquals(Path.of("/env/web"), resolve(env = mapOf(ENV_WEB_DIR to "/env/web")).webDir)
        assertEquals(
            Path.of("/flag/web"),
            resolve(args = listOf("--web-dir", "/flag/web"), env = mapOf(ENV_WEB_DIR to "/env/web")).webDir,
        )
    }

    @Test
    fun linuxUsesXdgDataHomeWhenSet() =
        assertEquals(
            Path.of("/xdg/suite-rol-5e"),
            resolve(env = mapOf("XDG_DATA_HOME" to "/xdg")).dataDir,
        )

    @Test
    fun linuxIgnoresBlankXdgDataHome() =
        assertEquals(
            Path.of("/home/u/.local/share/suite-rol-5e"),
            resolve(env = mapOf("XDG_DATA_HOME" to "")).dataDir,
        )

    @Test
    fun windowsUsesAppData() =
        assertEquals(
            Path.of("C:/Users/u/AppData/Roaming/suite-rol-5e"),
            resolve(env = mapOf("APPDATA" to "C:/Users/u/AppData/Roaming"), os = OperatingSystem.WINDOWS).dataDir,
        )

    @Test
    fun windowsFallsBackToHomeWhenAppDataMissing() =
        assertEquals(
            Path.of("/home/u/AppData/Roaming/suite-rol-5e"),
            resolve(os = OperatingSystem.WINDOWS).dataDir,
        )

    @Test
    fun windowsIgnoresXdgDataHome() =
        assertEquals(
            Path.of("/home/u/AppData/Roaming/suite-rol-5e"),
            resolve(env = mapOf("XDG_DATA_HOME" to "/xdg"), os = OperatingSystem.WINDOWS).dataDir,
        )

    @Test
    fun macosUsesApplicationSupport() =
        assertEquals(
            Path.of("/home/u/Library/Application Support/suite-rol-5e"),
            resolve(env = mapOf("XDG_DATA_HOME" to "/xdg"), os = OperatingSystem.MACOS).dataDir,
        )

    @Test
    fun unknownOrMalformedArgumentsAreRejected() {
        assertFailsWith<ConfigException> { resolve(args = listOf("--nope", "1")) }
        assertFailsWith<ConfigException> { resolve(args = listOf("stray")) }
        assertFailsWith<ConfigException> { resolve(args = listOf("--port")) }
    }

    @Test
    fun operatingSystemFromName() {
        assertEquals(OperatingSystem.WINDOWS, OperatingSystem.fromName("Windows 11"))
        assertEquals(OperatingSystem.MACOS, OperatingSystem.fromName("Mac OS X"))
        assertEquals(OperatingSystem.MACOS, OperatingSystem.fromName("Darwin"))
        assertEquals(OperatingSystem.LINUX, OperatingSystem.fromName("Linux"))
        assertEquals(OperatingSystem.LINUX, OperatingSystem.fromName("FreeBSD"))
    }
}
