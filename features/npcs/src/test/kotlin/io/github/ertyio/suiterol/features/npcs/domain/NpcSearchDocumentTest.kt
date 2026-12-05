// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** FR-018 (spec 006): the long texts of an NPC are indexed as Markdown; the other fields are not. */
class NpcSearchDocumentTest {
    @Test
    fun `marks the description and the secret part as Markdown`() {
        val npc =
            Npc(
                Uuid.random(),
                "Elira",
                "la del faro",
                "**Mercader**",
                "Venganza",
                listOf("espía"),
                Instant.fromEpochMilliseconds(0),
                Instant.fromEpochMilliseconds(0),
                secret = "Vigila el *faro*",
            )
        val markdown = npc.toSearchDocument().fields.associate { it.key to it.markdown }
        assertEquals(
            mapOf(
                "name" to false,
                "disambiguator" to false,
                "description" to true,
                "motivations" to false,
                "tags" to false,
                "secret" to true,
            ),
            markdown,
        )
    }
}
