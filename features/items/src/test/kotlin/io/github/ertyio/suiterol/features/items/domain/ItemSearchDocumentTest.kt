// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** FR-018 (spec 006): the long texts of an object are indexed as Markdown; the other fields are not. */
class ItemSearchDocumentTest {
    @Test
    fun `marks the description and the secret part as Markdown`() {
        val item =
            Item(
                Uuid.random(),
                "Gremio de la Marea",
                "viejo",
                "**Comercio**",
                listOf("gremio"),
                "Un *pacto*",
                Instant.fromEpochMilliseconds(0),
                Instant.fromEpochMilliseconds(0),
            )
        val markdown = item.toSearchDocument().fields.associate { it.key to it.markdown }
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
