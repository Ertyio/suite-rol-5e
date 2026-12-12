// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.uuid.Uuid

/**
 * Everything the rest of the system knows about one [EntityType] (spec 015 FR-001). The feature that owns the type
 * provides it and the composition root registers it in the [EntityTypeRegistry]; no other code branches on the type.
 */
interface EntityTypeDefinition {
    /** The type this definition is of. */
    val type: EntityType get() = describer.type

    /** The summary, the search document and the porting of the entities. */
    val describer: EntityDescriber

    /** The long texts of the entities that admit mentions. */
    val texts: MentionTexts

    /** How many entities there are, and which. */
    val census: EntityCensus

    /** What the entities are for the common knowledge. */
    val knowledgeRole: KnowledgeRole

    /** How the search treats the entities, when it differs from the rest. */
    val searchTraits: SearchTraits

    /** Where the entities go in a portable package and what the format documents show of them. */
    val packaging: PackageEntry

    /** The free types or roles the entities are filtered by (spec 017); null when the type has no such filter. */
    val classification: Classification? get() = null
}

/**
 * The long texts of the entities of one type that admit mentions. The common knowledge block is not one of them:
 * `knowledge` owns it for every type.
 */
interface MentionTexts {
    /** The Markdown of [field] of the entity [id]; null without text, entity or such a field in the type. */
    fun read(
        id: Uuid,
        field: MentionField,
    ): String?

    /**
     * Replaces the text, keeping the modification time, and reindexes the entity. Throws [IllegalArgumentException]
     * for a [field] the type does not have, and the not-found error of the feature for an unknown [id].
     */
    fun rewrite(
        id: Uuid,
        field: MentionField,
        markdown: String,
    )
}

/** The entities of one type in the open campaign. */
interface EntityCensus {
    /** How many there are. */
    fun count(): Int

    /** The references of all of them, to rebuild what derives from them (after an import). */
    fun refs(): List<EntityRef>
}

/** What the entities of a type are for the common knowledge; every type declares its case. */
enum class KnowledgeRole {
    /** They can have a common knowledge block. */
    SOURCE,

    /** They keep copies of the blocks. */
    HOLDER,

    /** They have no part in it. */
    NONE,
}

/** How the search treats the entities of a type; the default values are the general rule. */
data class SearchTraits(
    /** The keys of the [SearchField]s that rank below the rest, besides those that are weak for every type. */
    val weakFields: Set<String> = emptySet(),
    /** Whether a result takes its name and its marks from the summary, because the entity can have no name. */
    val namedBySummary: Boolean = false,
)
