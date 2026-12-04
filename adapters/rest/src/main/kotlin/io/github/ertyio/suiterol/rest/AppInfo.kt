// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import kotlinx.serialization.Serializable

/** Name and version of the running application (the version is the Gradle project version). */
@Serializable
data class AppInfo(
    val name: String,
    val version: String,
)
