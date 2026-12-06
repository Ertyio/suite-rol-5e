// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.features.knowledge.domain.CopyState
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A PC that holds a copy of a block, with the state of that copy (FR-009). */
data class BlockAssignee(
    val pcId: Uuid,
    val name: String,
    val state: CopyState,
)

/** A block with its source and the PCs that hold a copy: [text] and [updatedAt] are null when there is no block. */
data class BlockView(
    val source: EntityRef,
    val sourceName: String,
    val text: String?,
    val updatedAt: Instant?,
    val assignees: List<BlockAssignee>,
)

/** The source of a copy: its current name, or its last one when it no longer [exists] (FR-017). */
data class CopySource(
    val ref: EntityRef,
    val name: String,
    val exists: Boolean,
)

/** One copy of a PC; [outdated] is computed when read (FR-015). */
data class CopyView(
    val source: CopySource,
    val text: String,
    val copiedAt: Instant,
    val outdated: Boolean,
)

/** The state of one related source that has a block, for the PC (FR-012, FR-013). */
data class SourceStateView(
    val source: EntityRef,
    val state: CopyState,
)

/** The common knowledge of a PC: its copies, alphabetically by source name, and the related sources with a block. */
data class PcCommonKnowledgeView(
    val copies: List<CopyView>,
    val sources: List<SourceStateView>,
)
