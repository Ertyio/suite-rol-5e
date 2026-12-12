// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.Classification
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** What the roles of one NPC or PC need of it: its [id], when it was [createdAt] and its text [roles]. */
internal class RoleOwner(
    val id: Uuid,
    val createdAt: Instant,
    val roles: List<String>,
)

/**
 * The "Rol" classification of NPCs or PCs (spec 017 FR-020): their text roles plus the names of their classes or
 * trades. Only the composition root sees `npcs`, `player-characters` and `links` together (ADR-0002). The classes'
 * specializations are not included (FR-021): [classNames] gives only the classes a character has itself.
 */
internal class CharacterRoles(
    private val owners: () -> List<RoleOwner>,
    private val classNames: () -> List<Pair<Uuid, String>>,
) : Classification {
    override val kind: ClassificationKind = ClassificationKind.ROLE

    override fun labels(): List<ClassLabel> {
        val all = owners()
        val createdAt = all.associate { it.id to it.createdAt }
        val written = all.flatMap { owner -> owner.roles.map { ClassLabel(owner.id, it, owner.createdAt) } }
        val classes = classNames().mapNotNull { (id, name) -> createdAt[id]?.let { ClassLabel(id, name, it) } }
        return written + classes
    }
}
