// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.MentionTokens
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The entity with this id, whatever its type, or null: a token only carries the id. */
private fun EntityDirectory.find(id: Uuid): EntitySummary? =
    EntityType.entries.firstNotNullOfOrNull { summary(EntityRef(it, id)) }

/**
 * FR-003, FR-004, FR-009, NFR-007: the one way a long text is saved. It makes every token canonical and keeps the
 * `MENTION` links of the text in step with it.
 */
class SyncMentions(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Returns the text to store for the long text [field] of [source]: each name-following token carries the
     * current name of its entity (an own-text token keeps its text), and a token whose entity does not exist, or is
     * [source] itself, becomes its stored name as plain text. The `MENTION` links of that field become
     * one per distinct mentioned entity, in order of appearance. A null [markdown] (no text) removes them and returns
     * null. Runs inside the caller's transaction.
     */
    operator fun invoke(
        source: EntityRef,
        field: MentionField,
        markdown: String?,
    ): String? =
        transactions.inTransaction {
            val found = mutableMapOf<Uuid, EntitySummary?>()
            val targets = linkedMapOf<Uuid, EntitySummary>()
            val canonical =
                markdown?.let { text ->
                    MentionTokens.rewrite(text) { token ->
                        val target =
                            if (token.id in found) {
                                found[token.id]
                            } else {
                                val looked = if (token.id == source.id) null else directory.find(token.id)
                                looked.also { found[token.id] = it }
                            }
                        if (target != null) targets.putIfAbsent(token.id, target)
                        when {
                            target == null -> token.name
                            token.ownText -> null
                            else -> MentionTokens.render(target.name, token.id)
                        }
                    }
                }
            val now = clock.now()
            repository.replaceMentions(
                source.id,
                field,
                targets.values.map { Link(Uuid.generateV7(), LinkKind.MENTION, source, it.ref, now, field = field) },
            )
            canonical
        }
}

/**
 * FR-010: after an entity was renamed, the name in every token that points to it follows. A visited set per
 * operation stops the cascade when an owner reports a rename of its own while a text is rewritten (an untitled
 * information item takes its name from its text, plan 007 section 2.3).
 */
class MentionsRenamed(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val texts: MentionedTexts,
    private val transactions: TransactionRunner,
) {
    private val visiting = ThreadLocal<MutableSet<EntityRef>?>()

    /**
     * Rewrites the token names in every text that mentions [target], with the name the directory gives it now. A
     * text whose tokens already carry it is not written. Does nothing when [target] does not exist, or when it was
     * already visited in the running operation.
     */
    operator fun invoke(target: EntityRef) {
        val running = visiting.get()
        if (running != null) {
            if (running.add(target)) rewriteTexts(target)
            return
        }
        visiting.set(mutableSetOf(target))
        try {
            transactions.inTransaction { rewriteTexts(target) }
        } finally {
            visiting.remove()
        }
    }

    private fun rewriteTexts(target: EntityRef) {
        val name = directory.summary(target)?.name ?: return
        repository.toTargets(LinkKind.MENTION, listOf(target.id)).forEach { link ->
            val field = link.field ?: return@forEach
            val text = texts.read(link.source, field) ?: return@forEach
            val renamed =
                MentionTokens.rewrite(text) {
                    if (it.id == target.id && !it.ownText && it.name != name) {
                        MentionTokens.render(name, target.id)
                    } else {
                        null
                    }
                }
            if (renamed != text) texts.write(link.source, field, renamed)
        }
    }
}

/**
 * FR-012: removes everything that ties an entity to the others before it is deleted. The owner deletes the
 * entity itself and its search document afterwards, in the same transaction.
 */
class RemoveEntityLinks(
    private val repository: LinkRepository,
    private val texts: MentionedTexts,
    private val transactions: TransactionRunner,
    private val frequentsChanged: FrequentsChanged,
    private val membershipChanged: MembershipChanged,
    private val relationsRemoved: RelationsRemoved,
) {
    /**
     * Turns every mention of [target] in other texts into its stored name as plain text (the texts are written
     * without touching their `updatedAt`), then deletes every link from or to it, with their highlights, which
     * includes the `MENTION` links of its own texts and its free relations. NPCs that frequented it and members of it
     * are reported to the callbacks once the links are gone, and the search documents of its relations are removed.
     */
    operator fun invoke(target: EntityRef) {
        transactions.inTransaction {
            repository.toTargets(LinkKind.MENTION, listOf(target.id)).forEach { link ->
                val field = link.field ?: return@forEach
                val text = texts.read(link.source, field) ?: return@forEach
                val plain = MentionTokens.toPlainText(text, target.id)
                if (plain != text) texts.write(link.source, field, plain)
            }
            val involving = repository.involving(target.id)
            val ties = involving.filter { it.target.id == target.id }
            repository.deleteAllOf(target.id)
            ties
                .filter { it.kind == LinkKind.FREQUENTS }
                .map { it.source }
                .distinct()
                .forEach(frequentsChanged::changed)
            ties
                .filter { it.kind == LinkKind.MEMBER_OF }
                .map { it.source }
                .distinct()
                .forEach(membershipChanged::changed)
            relationsRemoved.removed(target.id)
        }
    }
}

/** A long text that mentions an entity: [field] of [source]. */
data class MentionedInEntry(
    val source: EntitySummary,
    val field: MentionField,
)

/** FR-006: the texts that mention an entity, newest first. */
class MentionedIn(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /**
     * The texts that mention [entityId], newest first by the source's `updatedAt` (sources without one last, then
     * by name). Items that also have an `ABOUT` link to it are left out: they already show in its "Información"
     * list. Throws [EntityNotFound] when no entity has this id.
     */
    operator fun invoke(entityId: Uuid): List<MentionedInEntry> {
        directory.find(entityId) ?: throw EntityNotFound(EntityRef(EntityType.NPC, entityId))
        val about = repository.toTargets(LinkKind.ABOUT, listOf(entityId)).mapTo(mutableSetOf()) { it.source.id }
        return repository
            .toTargets(LinkKind.MENTION, listOf(entityId))
            .filter { it.source.id !in about }
            .mapNotNull { link ->
                val field = link.field ?: return@mapNotNull null
                directory.summary(link.source)?.let { MentionedInEntry(it, field) }
            }.sortedWith(
                compareBy<MentionedInEntry> { it.source.updatedAt == null }
                    .thenByDescending { it.source.updatedAt }
                    .thenBy(summaryOrder) { it.source }
                    .thenBy { it.field },
            )
    }
}

/** FR-003: the entity a token points to, whatever its type, so the web can open its sheet from the id alone. */
class FindEntity(
    private val directory: EntityDirectory,
) {
    /** The summary of [entityId]. Throws [EntityNotFound] when no entity has this id. */
    operator fun invoke(entityId: Uuid): EntitySummary =
        directory.find(entityId) ?: throw EntityNotFound(EntityRef(EntityType.NPC, entityId))
}

/** What deleting an entity would take with it, by kind of link (FR-011). */
data class LinkImpact(
    val memberships: Int,
    val attitudes: Int,
    val frequents: Int,
    val operatesIn: Int,
    val about: Int,
    val highlights: Int,
    val mentionedIn: Int,
    /** `HAS_CLASS` links of the entity: the characters that have a class, or the classes a character has (spec 008). */
    val roles: Int,
    /** `FREE_RELATION` links of the entity, in either direction (spec 009 FR-019). */
    val freeRelations: Int,
    /** `SPECIALIZES` links of the entity, in either direction (spec 014 FR-020). */
    val specializations: Int,
    /** `HOLDS` links of the entity, in either direction: the objects a character has, or its holders (spec 016). */
    val holds: Int,
    /** `LOCATED_IN` links of the entity, in either direction: the locations of an object, or its objects (spec 016). */
    val locatedIn: Int,
)

/** FR-011: the counts the deletion impact shows. */
class LinkCounts(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /**
     * Counts the links that start or end at [target] by kind, the highlights on them, and the texts of other
     * entities that mention it. The `MENTION` links of its own texts are not counted. Throws [EntityNotFound] when
     * it does not exist.
     */
    operator fun invoke(target: EntityRef): LinkImpact {
        directory.require(target)
        val links = repository.involving(target.id)

        fun count(kind: LinkKind) = links.count { it.kind == kind }
        return LinkImpact(
            memberships = count(LinkKind.MEMBER_OF),
            attitudes = count(LinkKind.ATTITUDE_TOWARDS),
            frequents = count(LinkKind.FREQUENTS),
            operatesIn = count(LinkKind.OPERATES_IN),
            about = count(LinkKind.ABOUT),
            highlights = repository.highlightCountOf(target.id),
            mentionedIn = links.count { it.kind == LinkKind.MENTION && it.target.id == target.id },
            roles = count(LinkKind.HAS_CLASS),
            freeRelations = count(LinkKind.FREE_RELATION),
            specializations = count(LinkKind.SPECIALIZES),
            holds = count(LinkKind.HOLDS),
            locatedIn = count(LinkKind.LOCATED_IN),
        )
    }
}
