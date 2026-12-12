// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * A typed link between two entities (ADR-0009 section 2). [attitude] and [note] are used by attitude links only;
 * [field] is set only for `MENTION` links: the long text of the source that holds the mention. [quantity] (text with
 * a point, never a number) and [unit] are used by "Tiene" and "Está en" links only (spec 016 FR-009).
 */
data class Link(
    val id: Uuid,
    val kind: LinkKind,
    val source: EntityRef,
    val target: EntityRef,
    val createdAt: Instant,
    val attitude: String? = null,
    val note: String? = null,
    val field: MentionField? = null,
    val quantity: String? = null,
    val unit: String? = null,
)

/** The highlight of the PC [holderId] on the link [linkId], as stored (spec 008 FR-025). */
data class LinkHighlight(
    val linkId: Uuid,
    val holderId: Uuid,
    val createdAt: Instant,
)

/** A location an NPC frequents, with its [path] from the root of the location tree (itself last). */
data class FrequentedLocation(
    val location: EntitySummary,
    val path: List<EntitySummary>,
)

/**
 * An NPC that frequents [location]. [relativePath] runs from just below the location that was asked for down to
 * [location]; it is empty when [location] is the asked-for one (FR-023).
 */
data class NpcAtLocation(
    val npc: EntitySummary,
    val location: EntitySummary,
    val relativePath: List<EntitySummary>,
)

/** A PC that knows [location]; [relativePath] is as in [NpcAtLocation] (spec 011 FR-010). */
data class PcAtLocation(
    val pc: EntitySummary,
    val location: EntitySummary,
    val relativePath: List<EntitySummary>,
)

/** The organizations, known locations and classes of a PC, as ids (spec 008 FR-012, FR-013). */
data class KnowledgeSources(
    val organizations: List<Uuid>,
    val locations: List<Uuid>,
    val classes: List<Uuid>,
)

/** The longest note of an attitude (FR-010). */
const val NOTE_MAX = 500

/** The value of an attitude (FR-010): Confía, Neutral, Desconfía, Hostil. "Sin indicar" is no link. */
enum class AttitudeValue { TRUSTS, NEUTRAL, DISTRUSTS, HOSTILE }

/** An attitude of an NPC as the NPC's sheet shows it: [pc] is the PC it is directed at (FR-011). */
data class AttitudeOfNpc(
    val linkId: Uuid,
    val pc: EntitySummary,
    val value: AttitudeValue,
    val note: String?,
)

/** An attitude towards a PC as the PC's sheet shows it; [highlighted] says whether that PC marked it (FR-025). */
data class AttitudeTowardsPc(
    val linkId: Uuid,
    val npc: EntitySummary,
    val value: AttitudeValue,
    val note: String?,
    val highlighted: Boolean,
)

/** A member of an organization; its type is in `member.ref.type` (NPC or PC) and `member.inactive` marks PCs. */
data class OrganizationMember(
    val linkId: Uuid,
    val member: EntitySummary,
)

/** An organization an NPC belongs to. */
data class OrganizationOfNpc(
    val linkId: Uuid,
    val organization: EntitySummary,
)

/** The types and the description of an organization, as `links` shows them on a PC's sheet (never its secret part). */
data class OrganizationInfo(
    val types: List<String>,
    val description: String?,
)

/** An organization a PC belongs to, with what its collapsible shows (FR-024) and the PC's highlight (FR-025). */
data class OrganizationOfPc(
    val linkId: Uuid,
    val organization: EntitySummary,
    val types: List<String>,
    val description: String?,
    val highlighted: Boolean,
)

/** A location where an organization operates, with its [path] from the root of the location tree. */
data class LocationOfOrganization(
    val linkId: Uuid,
    val location: EntitySummary,
    val path: List<EntitySummary>,
)

/** An organization operating at [location]; [relativePath] is as in [NpcAtLocation]. */
data class OrganizationAtLocation(
    val linkId: Uuid,
    val organization: EntitySummary,
    val location: EntitySummary,
    val relativePath: List<EntitySummary>,
)

/** An object a PC or an NPC has ("Tiene", spec 016 FR-014); [quantity] is text with a point, never a number. */
data class HeldItem(
    val linkId: Uuid,
    val item: EntitySummary,
    val quantity: String?,
    val unit: String?,
)

/** A PC or an NPC that has an object (spec 016 FR-012); its type is in `holder.ref.type`. */
data class ItemHolder(
    val linkId: Uuid,
    val holder: EntitySummary,
    val quantity: String?,
    val unit: String?,
)

/** A location where an object is ("Está en", spec 016 FR-013), with its [path] from the root of the location tree. */
data class ItemLocation(
    val linkId: Uuid,
    val location: EntitySummary,
    val path: List<EntitySummary>,
    val quantity: String?,
    val unit: String?,
)

/** An object in [location]; [relativePath] is as in [NpcAtLocation] (spec 016 FR-013). */
data class ItemAtLocation(
    val linkId: Uuid,
    val item: EntitySummary,
    val location: EntitySummary,
    val relativePath: List<EntitySummary>,
    val quantity: String?,
    val unit: String?,
)

private fun key(text: String?): String = NameKey.of(text.orEmpty()).value

/** Orders summaries alphabetically ignoring case and accents, then by disambiguator and id. */
val summaryOrder: Comparator<EntitySummary> =
    compareBy<EntitySummary>({ key(it.name) }, { key(it.disambiguator) }).thenBy { it.ref.id.toString() }
