// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.features.links.application.FreeRelationView
import io.github.ertyio.suiterol.features.links.domain.RelationRow
import io.github.ertyio.suiterol.features.links.domain.TypedRelation
import kotlinx.serialization.Serializable

/** A typed link of the section (spec 010): a relation of the sheets shown beside the free ones. */
@Serializable
data class TypedRelationDto(
    /** The link id, or `inside:<childLocationId>` for `INSIDE`. */
    val key: String,
    /**
     * `MEMBER_OF`, `FREQUENTS`, `KNOWS`, `OPERATES_IN`, `INSIDE`, `ATTITUDE_TOWARDS`, `ROLE`, `SPECIALIZES`, `HOLDS`
     * or `LOCATED_IN`.
     */
    val kind: String,
    /** The stored link; absent for `INSIDE`, which is the parent of a location. */
    val linkId: String? = null,
    val source: RelationEndDto,
    val target: RelationEndDto,
    /** `TRUSTS`, `NEUTRAL`, `DISTRUSTS` or `HOSTILE`; attitudes only. */
    val attitude: String? = null,
    /** The note of an attitude. */
    val note: String? = null,
    /** `HOLDS` and `LOCATED_IN` only: a positive decimal as text with a point, kept digit by digit. */
    val quantity: String? = null,
    /** `HOLDS` and `LOCATED_IN` only: free text of 1 to 20 characters. */
    val unit: String? = null,
    /** ISO-8601 instant: when the link was made (`INSIDE`: the last change of the child location). */
    val changedAt: String,
)

/** A row of the "Relaciones" section: a free relation with its typed chips, or typed links alone (spec 010 FR-003). */
@Serializable
data class RelationRowDto(
    val source: RelationEndDto,
    val target: RelationEndDto,
    /** The free relation of the row; absent in a row made of typed links only. */
    val relation: FreeRelationDto? = null,
    /** The typed links of the pair in the stored direction. */
    val typed: List<TypedRelationDto>,
)

/** The end of a typed link, from the summaries of the row (a typed link's ends are the row's ends). */
private fun EntityRef.endIn(row: RelationRow): RelationEndDto =
    listOf(row.source, row.target).first { it.ref == this }.toEndDto()

internal fun TypedRelation.toDto(row: RelationRow) =
    TypedRelationDto(
        key = key,
        kind = kind.name,
        linkId = linkId?.toString(),
        source = source.endIn(row),
        target = target.endIn(row),
        attitude = attitude?.name,
        note = note,
        quantity = quantity,
        unit = unit,
        changedAt = changedAt.toString(),
    )

internal fun RelationRow.toDto() =
    RelationRowDto(
        source = source.toEndDto(),
        target = target.toEndDto(),
        relation = relation?.let { FreeRelationView(it, source, target).toDto() },
        typed = typed.map { it.toDto(this) },
    )
