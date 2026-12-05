// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** FR-018 (spec 006): the long texts of a PC are indexed as Markdown; the other fields are not. */
class PlayerCharacterSearchDocumentTest {
    @Test
    fun `marks the description and the bonds as Markdown`() {
        val pc =
            PlayerCharacter(
                Uuid.random(),
                "Kael",
                "el joven",
                "Ana",
                "**Guerrero**",
                "Hermano de *Lyra*",
                true,
                Instant.fromEpochMilliseconds(0),
                Instant.fromEpochMilliseconds(0),
            )
        val markdown = pc.toSearchDocument().fields.associate { it.key to it.markdown }
        assertEquals(
            mapOf(
                "name" to false,
                "disambiguator" to false,
                "player" to false,
                "description" to true,
                "bonds" to true,
            ),
            markdown,
        )
    }
}
