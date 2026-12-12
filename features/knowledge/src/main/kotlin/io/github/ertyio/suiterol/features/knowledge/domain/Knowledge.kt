// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.KnowledgeRole
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * What each entity type is for the common knowledge (spec 015 FR-007), as its owner declares it: the types that can
 * have a block are the ones whose role is [KnowledgeRole.SOURCE] (spec 008 FR-008).
 */
class KnowledgeRoles(
    private val roles: Map<EntityType, KnowledgeRole>,
) {
    /** The types that can have a block, in the order of the map. */
    val sources: Set<EntityType> = roles.filterValues { it == KnowledgeRole.SOURCE }.keys

    /** The role of [type]; throws for a type that was not declared. */
    fun roleOf(type: EntityType): KnowledgeRole = roles.getValue(type)
}

/** The longest block of any source, in characters; every other long text keeps 10 000 (spec 014 FR-012). */
const val BLOCK_TEXT_MAX = 20_000

/**
 * The common knowledge block of a [source]: its Markdown [text] (never blank, canonical mentions) and when it was
 * last written by the game master (FR-008).
 */
data class CommonKnowledgeBlock(
    val source: EntityRef,
    val text: String,
    val updatedAt: Instant,
)

/**
 * The copy of a block that the PC [pc] holds (ADR-0016): the [text] of the block when it was copied, at [copiedAt].
 * It stores the source's last name in [sourceName]; the current name is shown while the source exists (FR-017).
 */
data class CommonKnowledgeCopy(
    val pc: Uuid,
    val source: EntityRef,
    val sourceName: String,
    val text: String,
    val copiedAt: Instant,
)

/** How a copy compares with its block (FR-009, FR-012, FR-015). */
enum class CopyState {
    /** The PC has no copy. */
    MISSING,

    /** The copy differs from the block. */
    OUTDATED,

    /** The copy is the block, or its source has no block. */
    UP_TO_DATE,
}

/** The state of [copy] (null: the PC has none) against the current [block] of its source (null: none) (FR-015). */
fun copyStateOf(
    copy: CommonKnowledgeCopy?,
    block: CommonKnowledgeBlock?,
): CopyState =
    when {
        copy == null -> CopyState.MISSING
        block == null || KnowledgeText.sameKnowledge(copy.text, block.text) -> CopyState.UP_TO_DATE
        else -> CopyState.OUTDATED
    }
