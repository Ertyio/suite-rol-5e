// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The size profiles and the folders of a package (plan §2): plain data, checked from the start. */
class ProfilesTest {
    @Test
    fun `the profiles hold the sizes of the plan`() {
        assertEquals(
            80,
            Profile.SMALL.counts.values
                .sum(),
        )
        assertEquals(
            800,
            Profile.MEDIUM.counts.values
                .sum(),
        )
        assertEquals(
            8_000,
            Profile.LARGE.counts.values
                .sum(),
        )
        assertEquals(
            listOf(4, 18, 12, 5, 20, 7, 6, 8),
            PackageFolder.entries.map { Profile.SMALL.counts.getValue(it) },
        )
    }

    @Test
    fun `every profile holds all eight folders, each within the limits`() {
        for (profile in Profile.entries) {
            assertEquals(PackageFolder.entries.toSet(), profile.counts.keys, profile.name)
            assertTrue(profile.counts.values.all { it in 3..20_000 }, profile.name)
        }
    }

    @Test
    fun `the folders and types are those of the format`() {
        assertEquals(
            listOf("pjs", "pnjs", "ubicaciones", "organizaciones", "informacion", "clases", "conceptos", "objetos"),
            PackageFolder.entries.map { it.folder },
        )
        assertEquals(
            listOf("pj", "pnj", "ubicacion", "organizacion", "informacion", "clase", "concepto", "objeto"),
            PackageFolder.entries.map { it.type },
        )
    }
}
