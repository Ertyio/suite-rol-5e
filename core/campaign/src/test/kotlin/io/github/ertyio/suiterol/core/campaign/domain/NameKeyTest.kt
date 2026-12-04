// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class NameKeyTest {
    @Test
    fun `case, outer spaces and accents do not matter`() {
        assertEquals(NameKey.of("Elira"), NameKey.of("elira"))
        assertEquals(NameKey.of("Elira"), NameKey.of(" Élira "))
        assertEquals("elira", NameKey.of(" Élira ").value)
    }

    @Test
    fun `inner runs of spaces collapse`() {
        assertEquals("puerto gris", NameKey.of("  Puerto \t  Gris ").value)
    }

    @Test
    fun `different names have different keys`() {
        assertNotEquals(NameKey.of("Elira"), NameKey.of("Elia"))
        assertNotEquals(NameKey.of("Puerto Gris"), NameKey.of("PuertoGris"))
    }

    @Test
    fun `a table of accented names folds to their plain form`() {
        val table =
            mapOf(
                "Élira" to "elira",
                "Ñandú" to "nandu",
                "Müller" to "muller",
                "François Çelik" to "francois celik",
                "São Tomé" to "sao tome",
                "Łukasz Žižek" to "łukasz zizek",
                "Dvořák" to "dvorak",
                "Škoda Âme" to "skoda ame",
                "Brontë Ångström" to "bronte angstrom",
                "Garçon Ýñigo" to "garcon ynigo",
                "Iñaki Öhman" to "inaki ohman",
                "Gżegżółka" to "gzegzołka",
                "Ŵŷ Ĵĥ" to "wy jh",
                "Árbol Último" to "arbol ultimo",
                "Crème Brûlée" to "creme brulee",
                "Ōkami Őrs" to "okami ors",
                "Ünter Ĩńķ" to "unter ink",
            )
        for ((name, plain) in table) {
            assertEquals(plain, NameKey.of(name).value, name)
        }
    }

    @Test
    fun `decomposed accents fold like composed ones`() {
        assertEquals(NameKey.of("Élira"), NameKey.of("Élira"))
    }

    @Test
    fun `letters without decomposition are only lowercased`() {
        assertEquals("straße", NameKey.of("STRAßE").value)
    }

    @Test
    fun `a blank text has an empty key`() {
        assertEquals("", NameKey.of("  \t ").value)
    }
}
