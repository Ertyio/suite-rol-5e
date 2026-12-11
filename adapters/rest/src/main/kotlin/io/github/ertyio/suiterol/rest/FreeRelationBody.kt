// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.application.FreeRelationView
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.LabelSuggestion
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/** An end of a free relation: an entity of any type. */
@Serializable
data class RelationEndDto(
    val id: String,
    /** `NPC`, `PC`, `LOCATION`, `ORGANIZATION`, `INFORMATION`, `CHARACTER_CLASS` or `WORLD_CONCEPT`. */
    val type: EntityType,
    val name: String,
    val disambiguator: String? = null,
    /** The image of the portrait of an NPC or a PC; absent when there is none or the entity is of another type. */
    val portraitImageId: String? = null,
)

/** A free relation between two entities. */
@Serializable
data class FreeRelationDto(
    val id: String,
    val source: RelationEndDto,
    val target: RelationEndDto,
    /** The relation read from the source to the target; one line, at most 80 characters. */
    val label: String,
    /** The relation read from the target to the source, when it has one. */
    val inverseLabel: String? = null,
    val categories: List<String>,
    /** `CURRENT`, `PAST`, `FUTURE` or `UNSPECIFIED`. */
    val validity: String,
    val draft: Boolean,
    val description: String? = null,
    val highlighted: Boolean,
    /** ISO-8601 instant. */
    val createdAt: String,
    /** ISO-8601 instant of the last create or edit. */
    val updatedAt: String,
)

/** A label (or inverse label) in use in the campaign. */
@Serializable
data class RelationLabelSuggestionDto(
    val text: String,
    /** The text most often used on the other side together with it. */
    val pairedWith: String? = null,
    /** How many relations have it as label or inverse label. */
    val uses: Int,
)

/** Body of `POST /api/campaigns/{campaignId}/relations`. */
@Serializable
data class CreateFreeRelationRequest(
    /** Required id of the source entity. */
    val sourceId: String = "",
    /** Required id of the target entity; it must differ from the source. */
    val targetId: String = "",
    /** Required, one line, at most 80 characters. */
    val label: String = "",
    /** Optional, at most 80 characters. */
    val inverseLabel: String? = null,
    /** Optional, each at most 40 characters. */
    val categories: List<String>? = null,
    /** `CURRENT`, `PAST`, `FUTURE` or `UNSPECIFIED` (the default). */
    val validity: String? = null,
    val draft: Boolean? = null,
    /** Optional, at most 10,000 characters. */
    val description: String? = null,
    val highlighted: Boolean? = null,
)

internal fun EntitySummary.toEndDto() =
    RelationEndDto(ref.id.toString(), ref.type, name, disambiguator, portraitImageId?.toString())

internal fun FreeRelationView.toDto() =
    FreeRelationDto(
        id = relation.id.toString(),
        source = source.toEndDto(),
        target = target.toEndDto(),
        label = relation.label,
        inverseLabel = relation.inverseLabel,
        categories = relation.categories,
        validity = relation.validity.name,
        draft = relation.draft,
        description = relation.description,
        highlighted = relation.highlighted,
        createdAt = relation.createdAt.toString(),
        updatedAt = relation.updatedAt.toString(),
    )

internal fun LabelSuggestion.toDto() = RelationLabelSuggestionDto(text, pairedWith, uses)

private fun String.toIdOrMalformed(): Uuid = runCatching { Uuid.parse(this) }.getOrNull() ?: throw MalformedBody()

internal fun String.toValidity(): RelationValidity =
    RelationValidity.entries.firstOrNull { it.name == this } ?: throw MalformedBody()

/** The text of a field that must be one line (FR-003): a line break inside it throws [MalformedBody] (400). */
internal fun String.oneLineOrMalformed(): String =
    if (trim().any {
            it == '\n' || it == '\r'
        }
    ) {
        throw MalformedBody()
    } else {
        this
    }

internal fun CreateFreeRelationRequest.toNewRelation() =
    NewFreeRelation(
        sourceId = sourceId.toIdOrMalformed(),
        targetId = targetId.toIdOrMalformed(),
        label = label.oneLineOrMalformed(),
        inverseLabel = inverseLabel?.oneLineOrMalformed(),
        categories = categories.orEmpty().map { it.oneLineOrMalformed() },
        validity = validity?.toValidity() ?: RelationValidity.UNSPECIFIED,
        draft = draft ?: false,
        description = description,
        highlighted = highlighted ?: false,
    )
