// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The typed kinds of the section (spec 010 section 4, plus [SPECIALIZES] from spec 014 FR-018): each reads as
 * [sourceReading] from its source and as [targetReading] from its target. [linkKind] is the stored link, null for
 * [INSIDE], which is a location's parent. `FREQUENTS` is the `FREQUENTS` link from an NPC and `KNOWS` the same link
 * from a PC.
 */
enum class TypedRelationKind(
    val sourceReading: String,
    val targetReading: String,
    val sourceTypes: Set<EntityType>,
    val targetTypes: Set<EntityType>,
    val linkKind: LinkKind?,
) {
    MEMBER_OF(
        "miembro de",
        "tiene como miembro",
        setOf(EntityType.NPC, EntityType.PC),
        setOf(EntityType.ORGANIZATION),
        LinkKind.MEMBER_OF,
    ),
    FREQUENTS(
        "frecuenta",
        "es frecuentada por",
        setOf(EntityType.NPC),
        setOf(EntityType.LOCATION),
        LinkKind.FREQUENTS,
    ),
    KNOWS(
        "conoce",
        "es conocida por",
        setOf(EntityType.PC),
        setOf(EntityType.LOCATION),
        LinkKind.FREQUENTS,
    ),
    OPERATES_IN(
        "opera en",
        "tiene operando a",
        setOf(EntityType.ORGANIZATION),
        setOf(EntityType.LOCATION),
        LinkKind.OPERATES_IN,
    ),
    INSIDE(
        "dentro de",
        "contiene",
        setOf(EntityType.LOCATION),
        setOf(EntityType.LOCATION),
        null,
    ),
    ATTITUDE_TOWARDS(
        "actitud hacia",
        "actitud de",
        setOf(EntityType.NPC),
        setOf(EntityType.PC),
        LinkKind.ATTITUDE_TOWARDS,
    ),
    ROLE(
        "tiene el rol",
        "es rol de",
        setOf(EntityType.NPC, EntityType.PC),
        setOf(EntityType.CHARACTER_CLASS),
        LinkKind.HAS_CLASS,
    ),
    SPECIALIZES(
        "es especialización de",
        "tiene como especialización",
        setOf(EntityType.CHARACTER_CLASS),
        setOf(EntityType.CHARACTER_CLASS),
        LinkKind.SPECIALIZES,
    ),
    HOLDS(
        "tiene",
        "en manos de",
        setOf(EntityType.NPC, EntityType.PC),
        setOf(EntityType.ITEM),
        LinkKind.HOLDS,
    ),
    LOCATED_IN(
        "está en",
        "alberga",
        setOf(EntityType.ITEM),
        setOf(EntityType.LOCATION),
        LinkKind.LOCATED_IN,
    ),
    ;

    /** True when a link of this kind may go from an entity of type [source] to one of type [target]. */
    fun admits(
        source: EntityType,
        target: EntityType,
    ): Boolean = source in sourceTypes && target in targetTypes

    /** The text of the relation as read from its source ([fromSource]) or from its target. */
    fun reading(fromSource: Boolean): String = if (fromSource) sourceReading else targetReading

    companion object {
        /** The stored link kinds that are typed relations; `MENTION`, `ABOUT` and `FREE_RELATION` are not. */
        val storedLinkKinds: Set<LinkKind> = entries.mapNotNullTo(mutableSetOf()) { it.linkKind }

        /** The typed kind of [link], or null when the link is not one (a mention, an "about", a free relation). */
        fun of(link: Link): TypedRelationKind? =
            when (link.kind) {
                LinkKind.MEMBER_OF -> MEMBER_OF
                LinkKind.FREQUENTS -> if (link.source.type == EntityType.PC) KNOWS else FREQUENTS
                LinkKind.OPERATES_IN -> OPERATES_IN
                LinkKind.ATTITUDE_TOWARDS -> ATTITUDE_TOWARDS
                LinkKind.HAS_CLASS -> ROLE
                LinkKind.SPECIALIZES -> SPECIALIZES
                LinkKind.HOLDS -> HOLDS
                LinkKind.LOCATED_IN -> LOCATED_IN
                else -> null
            }
    }
}

/**
 * A typed link as the section sees it. [key] is the link id, or `inside:<childId>` for [TypedRelationKind.INSIDE],
 * which has no [linkId]; [changedAt] is the link's creation time, or the child location's last change for `INSIDE`
 * (spec 010 section 8). [attitude] and [note] are set for an attitude only; [quantity] (text with a point) and [unit]
 * for "Tiene" and "Está en" only (spec 016 FR-018).
 */
data class TypedRelation(
    val key: String,
    val kind: TypedRelationKind,
    val source: EntityRef,
    val target: EntityRef,
    val linkId: Uuid?,
    val attitude: AttitudeValue?,
    val note: String?,
    val changedAt: Instant,
    val quantity: String? = null,
    val unit: String? = null,
) {
    /** True when [entityId] is one of the two ends. */
    fun involves(entityId: Uuid): Boolean = source.id == entityId || target.id == entityId
}

/** The key of a "dentro de" relation: the child location holds it. */
fun insideKey(childId: Uuid): String = "inside:$childId"

/** A location and its parent: the storage of [TypedRelationKind.INSIDE]; [changedAt] is the child's last change. */
data class ParentLink(
    val child: EntitySummary,
    val parent: EntitySummary,
    val changedAt: Instant,
)

/** The typed relation of a stored link; null when the link is not a typed kind. */
fun Link.toTypedRelation(): TypedRelation? =
    TypedRelationKind.of(this)?.let { kind ->
        TypedRelation(
            key = id.toString(),
            kind = kind,
            source = source,
            target = target,
            linkId = id,
            attitude =
                if (kind ==
                    TypedRelationKind.ATTITUDE_TOWARDS
                ) {
                    attitude?.let { name ->
                        AttitudeValue.entries.firstOrNull {
                            it.name ==
                                name
                        }
                    }
                } else {
                    null
                },
            note = if (kind == TypedRelationKind.ATTITUDE_TOWARDS) note else null,
            changedAt = createdAt,
            quantity = quantity,
            unit = unit,
        )
    }

/** The typed relation "dentro de" of a [ParentLink]. */
fun ParentLink.toTypedRelation(): TypedRelation =
    TypedRelation(
        key = insideKey(child.ref.id),
        kind = TypedRelationKind.INSIDE,
        source = child.ref,
        target = parent.ref,
        linkId = null,
        attitude = null,
        note = null,
        changedAt = changedAt,
    )

/** Which relations a list keeps: both, only free ones, or only typed ones (spec 010 FR-004, "Clase"). */
enum class RelationClass { ALL, FREE, TYPED }

/** The filters of the rows (spec 010 FR-004, FR-005); null does not filter. [categoryKey] is a [relationKey]. */
data class RelationRowFilter(
    val entityId: Uuid? = null,
    val otherEntityId: Uuid? = null,
    val categoryKey: String? = null,
    val typedKind: TypedRelationKind? = null,
    val validity: RelationValidity? = null,
    val kind: RelationClass = RelationClass.ALL,
)

/**
 * A row of the section (spec 010 FR-003): a free [relation] with the [typed] links of its pair in its stored
 * direction as chips, or, when [relation] is null, typed links with no free relation in their direction. [source] and
 * [target] are the ends of the free relation or of the typed links, as stored.
 */
data class RelationRow(
    val source: EntitySummary,
    val target: EntitySummary,
    val relation: FreeRelation?,
    val typed: List<TypedRelation>,
)

/**
 * The texts of one relation for search (spec 010 plan 2.1): [key] is the free relation's or the typed link's key;
 * [targetReading] is null for a free relation without inverse label. The names include the disambiguator.
 */
data class RelationSearchText(
    val key: String,
    val source: EntityRef,
    val target: EntityRef,
    val sourceReading: String,
    val targetReading: String?,
    val sourceName: String,
    val targetName: String,
)
