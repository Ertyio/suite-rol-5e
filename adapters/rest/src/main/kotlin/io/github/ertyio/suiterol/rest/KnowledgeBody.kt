// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.knowledge.application.BlockAssignee
import io.github.ertyio.suiterol.features.knowledge.application.BlockView
import io.github.ertyio.suiterol.features.knowledge.application.CopyNotFound
import io.github.ertyio.suiterol.features.knowledge.application.CopyView
import io.github.ertyio.suiterol.features.knowledge.application.NoCommonKnowledge
import io.github.ertyio.suiterol.features.knowledge.application.PcCommonKnowledgeView
import io.github.ertyio.suiterol.features.knowledge.application.SourceNotFound
import io.github.ertyio.suiterol.features.knowledge.application.SourceStateView
import io.github.ertyio.suiterol.features.knowledge.application.UnsupportedSourceType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonArray
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.features.knowledge.application.PcNotFound as KnowledgePcNotFound

/** The source of a block: its type (`ORGANIZATION`, `LOCATION`, `CHARACTER_CLASS` or `WORLD_CONCEPT`), id and name. */
@Serializable
data class BlockSourceDto(
    val id: String,
    val type: EntityType,
    val name: String,
)

/** A PC that holds a copy of a block. */
@Serializable
data class BlockAssigneeDto(
    val pcId: String,
    val name: String,
    /** `UP_TO_DATE` or `OUTDATED`. */
    val state: String,
)

/** The common knowledge block of a source and the PCs that hold a copy of it. */
@Serializable
data class CommonKnowledgeBlockDto(
    val source: BlockSourceDto,
    /** The Markdown of the block; absent when the source has none. */
    val text: String? = null,
    /** When the game master last wrote the block; absent when there is none. */
    val updatedAt: String? = null,
    val assignees: List<BlockAssigneeDto>,
)

/** Body of `PUT /api/campaigns/{campaignId}/common-knowledge/blocks/{sourceId}`. */
@Serializable
data class WriteBlockRequest(
    /** At most 20,000 characters; absent, `null` or blank deletes the block. */
    val text: String? = null,
)

/** Body of `POST /api/campaigns/{campaignId}/common-knowledge/copies`. */
@Serializable
data class CopyToPcsRequest(
    val sourceId: String = "",
    val pcIds: List<String> = emptyList(),
)

/** The source of a copy: its current name while it exists, its last name when it does not. */
@Serializable
data class CopySourceDto(
    val id: String,
    val type: EntityType,
    val name: String,
    val exists: Boolean,
)

/** One copy of a block that a PC holds. */
@Serializable
data class CommonKnowledgeCopyDto(
    val source: CopySourceDto,
    /** The Markdown of the block when it was copied. */
    val text: String,
    val copiedAt: String,
    /** True when the block has changed since (renamed mentions do not count). */
    val outdated: Boolean,
)

/** The state of a source related to the PC that has a block. */
@Serializable
data class SourceStateDto(
    val sourceId: String,
    val type: EntityType,
    /** `MISSING`, `OUTDATED` or `UP_TO_DATE`. */
    val state: String,
)

/** The common knowledge of a PC: its copies and the state of the sources related to it. */
@Serializable
data class PcCommonKnowledgeDto(
    val copies: List<CommonKnowledgeCopyDto>,
    val sources: List<SourceStateDto>,
)

private fun BlockAssignee.toDto() = BlockAssigneeDto(pcId.toString(), name, state.name)

internal fun BlockView.toDto() =
    CommonKnowledgeBlockDto(
        BlockSourceDto(source.id.toString(), source.type, sourceName),
        text,
        updatedAt?.toString(),
        assignees.map { it.toDto() },
    )

private fun CopyView.toDto() =
    CommonKnowledgeCopyDto(
        CopySourceDto(source.ref.id.toString(), source.ref.type, source.name, source.exists),
        text,
        copiedAt.toString(),
        outdated,
    )

private fun SourceStateView.toDto() = SourceStateDto(source.id.toString(), source.type, state.name)

internal fun PcCommonKnowledgeView.toDto() = PcCommonKnowledgeDto(copies.map { it.toDto() }, sources.map { it.toDto() })

/** The `{sourceId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.sourceIdOrNotFound(): Uuid =
    parameters["sourceId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("sourceId")

/** An id of a request body; anything that is not an id throws [MalformedBody]. */
internal fun String.asBodyId(): Uuid = runCatching { Uuid.parse(this) }.getOrNull() ?: throw MalformedBody()

/** Maps the errors of the common knowledge to problems; called by [installProblemDetails]. */
internal fun StatusPagesConfig.knowledgeProblems() {
    exception<SourceNotFound> { call, _ -> call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound) }
    exception<KnowledgePcNotFound> { call, _ -> call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound) }
    exception<CopyNotFound> { call, _ -> call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound) }
    exception<UnsupportedSourceType> { call, _ ->
        call.respondProblem(
            ProblemSlug.VALIDATION_FAILED,
            HttpStatusCode.BadRequest,
            extra = mapOf("errors" to buildJsonArray { }),
        )
    }
    exception<NoCommonKnowledge> { call, _ ->
        call.respondProblem(ProblemSlug.NO_COMMON_KNOWLEDGE, HttpStatusCode.Conflict)
    }
}
