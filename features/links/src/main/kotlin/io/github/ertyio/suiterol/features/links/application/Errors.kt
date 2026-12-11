// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import kotlin.uuid.Uuid

sealed class LinkError(
    message: String,
) : RuntimeException(message)

/** An entity a link refers to (or asks about) does not exist in the campaign. */
class EntityNotFound(
    val ref: EntityRef,
) : LinkError("${ref.type} ${ref.id} not found")

/** The link does not exist, or it does not have the PC as an end, so the PC cannot highlight it (FR-025). */
class LinkNotFound(
    val linkId: Uuid,
) : LinkError("link $linkId not found")

/** The id of an `ABOUT` target is not a PC, NPC, location, organization, class or world concept of the campaign. */
class AboutTargetNotFound(
    val entityId: Uuid,
) : LinkError("entity $entityId is not a PC, NPC, location, organization, class or world concept of the campaign")

/** A free relation relates an entity to itself (spec 009 FR-002). */
class SameEntity(
    val entityId: Uuid,
) : LinkError("entity $entityId cannot be related to itself")

/** A free relation with the same ends, direction and label (ignoring case and accents) already exists (FR-002). */
class DuplicateRelation(
    val existingId: Uuid,
) : LinkError("the relation $existingId has the same ends, direction and label")

/** The relation cannot be read from the other end because it has no inverse label (FR-012). */
class NoInverseLabel(
    val relationId: Uuid,
) : LinkError("free relation $relationId has no inverse label")

/** The free relation does not exist. */
class FreeRelationNotFound(
    val relationId: Uuid,
) : LinkError("free relation $relationId not found")

/**
 * Spec 014 FR-017: a specialization from a class to itself, or one that would close a cycle. [path] names the
 * classes in order, from the would-be specialization through the would-be parent back to it (`[C, C]` for itself).
 */
class SpecializationCycle(
    val path: List<EntitySummary>,
) : LinkError("the specialization would close the cycle ${path.joinToString(" -> ") { it.name }}")

/** Spec 014 FR-016: the class [childId] is not a specialization of [parentId], so the link cannot be removed. */
class SpecializationNotFound(
    val childId: Uuid,
    val parentId: Uuid,
) : LinkError("class $childId is not a specialization of $parentId")
