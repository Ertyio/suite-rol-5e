// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import java.io.InputStream
import java.util.Properties

private object BuildInfoMarker

private const val RESOURCE = "/build-info.properties"

/** Reads the generated `build-info.properties` (name and Gradle project version). */
fun loadAppInfo(): AppInfo =
    BuildInfoMarker::class.java
        .getResourceAsStream(RESOURCE)
        ?.use(::parseAppInfo)
        ?: error("$RESOURCE not found on the classpath")

internal fun parseAppInfo(stream: InputStream): AppInfo {
    val props = Properties().apply { load(stream) }
    val name = props.getProperty("name") ?: error("build-info.properties: missing 'name'")
    val version = props.getProperty("version") ?: error("build-info.properties: missing 'version'")
    return AppInfo(name, version)
}
