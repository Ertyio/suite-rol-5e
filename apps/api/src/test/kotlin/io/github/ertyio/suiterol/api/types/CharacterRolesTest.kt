// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Spec 017 FR-020, FR-021: the roles of a character are its text roles and the names of its own classes. */
class CharacterRolesTest {
    private val early = Instant.parse("2026-12-01T10:00:00Z")
    private val late = Instant.parse("2026-12-02T10:00:00Z")
    private val elira = Uuid.generateV7()
    private val brann = Uuid.generateV7()

    @Test
    fun `joins the text roles and the class names, each with the creation time of its character`() {
        val roles =
            CharacterRoles(
                { listOf(RoleOwner(elira, early, listOf("Posadera")), RoleOwner(brann, late, listOf("herrero"))) },
                { listOf(elira to "Herrero", brann to "Herrero") },
            )
        assertEquals(ClassificationKind.ROLE, roles.kind)
        assertEquals(
            listOf(
                ClassLabel(elira, "Posadera", early),
                ClassLabel(brann, "herrero", late),
                ClassLabel(elira, "Herrero", early),
                ClassLabel(brann, "Herrero", late),
            ),
            roles.labels(),
        )
    }

    @Test
    fun `a class of a character that is no longer there is left out`() {
        val roles = CharacterRoles({ emptyList() }, { listOf(elira to "Herrero") })
        assertEquals(emptyList(), roles.labels())
    }
}
