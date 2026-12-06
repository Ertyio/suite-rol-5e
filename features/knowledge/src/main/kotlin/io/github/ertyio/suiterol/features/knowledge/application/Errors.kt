// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.knowledge.application

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import kotlin.uuid.Uuid

sealed class KnowledgeError(
    message: String,
) : RuntimeException(message)

/** The source entity does not exist in the campaign (404). */
class SourceNotFound(
    val id: Uuid,
) : KnowledgeError("Source $id not found")

/** The entity exists but its type cannot have a common knowledge block (400). */
class UnsupportedSourceType(
    val type: EntityType,
) : KnowledgeError("An entity of type $type has no common knowledge block")

/** The player character does not exist in the campaign (404). */
class PcNotFound(
    val id: Uuid,
) : KnowledgeError("Player character $id not found")

/** The source has no block to copy (409 `no-common-knowledge`). */
class NoCommonKnowledge(
    val sourceId: Uuid,
) : KnowledgeError("Source $sourceId has no common knowledge block")

/** The PC holds no copy of the source (404). */
class CopyNotFound(
    val pc: Uuid,
    val sourceId: Uuid,
) : KnowledgeError("Player character $pc has no copy of $sourceId")
