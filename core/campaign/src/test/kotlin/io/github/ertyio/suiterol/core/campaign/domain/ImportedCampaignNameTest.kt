// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ImportedCampaignNameTest {
    private fun of(
        name: String,
        vararg taken: String,
    ): String {
        val keys = taken.map { NameKey.of(it) }.toSet()
        return ImportedCampaignName.of(name) { it in keys }
    }

    @Test
    fun `a free name is kept`() = assertEquals("La Costa Rota", of("La Costa Rota", "Otra"))

    @Test
    fun `a taken name gets importada, then importada 2, 3`() {
        assertEquals("La Costa Rota (importada)", of("La Costa Rota", "La Costa Rota"))
        assertEquals(
            "La Costa Rota (importada 2)",
            of("La Costa Rota", "La Costa Rota", "La Costa Rota (importada)"),
        )
        assertEquals(
            "La Costa Rota (importada 3)",
            of("La Costa Rota", "La Costa Rota", "La Costa Rota (importada)", "La Costa Rota (importada 2)"),
        )
    }

    @Test
    fun `names are compared ignoring case and accents`() = assertEquals("Élira (importada)", of("Élira", "elira"))

    @Test
    fun `a long name is cut before the suffix`() {
        val name = "a".repeat(120)
        val result = of(name, name)
        assertEquals(120, result.length)
        assertEquals("a".repeat(120 - " (importada)".length) + " (importada)", result)
    }
}
