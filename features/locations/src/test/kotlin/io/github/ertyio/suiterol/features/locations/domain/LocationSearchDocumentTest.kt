// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** FR-018 (spec 006): the long texts of a location are indexed as Markdown; the other fields are not. */
class LocationSearchDocumentTest {
    @Test
    fun `marks the description and the secret part as Markdown`() {
        val location =
            Location(
                Uuid.random(),
                "Puerto Gris",
                "del norte",
                "**Ciudad**",
                listOf("puerto"),
                null,
                Instant.fromEpochMilliseconds(0),
                Instant.fromEpochMilliseconds(0),
                secret = "Un *tesoro*",
            )
        val markdown = location.toSearchDocument(null, null).fields.associate { it.key to it.markdown }
        assertEquals(
            mapOf(
                "name" to false,
                "disambiguator" to false,
                "description" to true,
                "tags" to false,
                "secret" to true,
            ),
            markdown,
        )
    }
}
