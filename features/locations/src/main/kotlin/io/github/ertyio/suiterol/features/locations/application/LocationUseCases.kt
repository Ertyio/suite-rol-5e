// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.locations.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.locations.domain.Location
import io.github.ertyio.suiterol.features.locations.domain.LocationNode
import io.github.ertyio.suiterol.features.locations.domain.LocationRef
import io.github.ertyio.suiterol.features.locations.domain.MAX_SUGGESTIONS
import io.github.ertyio.suiterol.features.locations.domain.locationOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives (plan 004 section 2.5). */
@Suppress("LongParameterList")
class LocationUseCases(
    val create: CreateLocation,
    val get: GetLocation,
    val tree: LocationTree,
    val update: UpdateLocation,
    val typeSuggestions: SuggestLocationTypes,
    val descendantsOf: DescendantsOf,
    val rewriteText: RewriteLocationText,
    val delete: DeleteLocation,
    val deletionImpact: LocationDeletionImpact,
    val all: AllLocations,
)

/** A location with its path from the root (itself included) and its directly contained locations. */
data class LocationDetails(
    val location: Location,
    val path: List<LocationRef>,
    val children: List<LocationRef>,
)

/** Values of a new location; text values are validated and trimmed by [CreateLocation]. */
data class NewLocation(
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    val types: List<String> = emptyList(),
    val parentId: Uuid? = null,
    val secret: String? = null,
)

/** Requested changes of a location; a [Change.Keep] field is left as it is. */
data class LocationChanges(
    val name: Change<String> = Change.Keep,
    val disambiguator: Change<String?> = Change.Keep,
    val description: Change<String?> = Change.Keep,
    val types: Change<List<String>> = Change.Keep,
    val parentId: Change<Uuid?> = Change.Keep,
    val secret: Change<String?> = Change.Keep,
)

private fun LocationRepository.detailsOf(location: Location): LocationDetails {
    val path = mutableListOf(location.toRef())
    val seen = mutableSetOf(location.id)
    var parentId = location.parentId
    while (parentId != null && seen.add(parentId)) {
        val parent = find(parentId) ?: break
        path.add(0, parent.toRef())
        parentId = parent.parentId
    }
    val children = childrenOf(location.id).map { it.toRef() }.sortedWith(locationOrder)
    return LocationDetails(location, path, children)
}

private fun LocationRepository.requireLocation(id: Uuid): Location = find(id) ?: throw LocationNotFound(id)

/** FR-013: the other locations that make [name] with [disambiguator] a repeated name. */
private fun LocationRepository.sameNameAs(
    name: String,
    disambiguator: String?,
    except: Uuid?,
): List<LocationRef> {
    val disambiguatorKey = disambiguator?.let { NameKey.of(it) }
    return findByNameKey(NameKey.of(name))
        .filter { it.id != except }
        .filter { disambiguatorKey == null || it.disambiguator?.let(NameKey::of) == disambiguatorKey }
        .map { it.toRef() }
        .sortedWith(locationOrder)
}

private class Validated(
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val types: List<String>,
    val secret: String?,
)

private fun validate(
    name: String,
    disambiguator: String?,
    description: String?,
    types: List<String>,
    secret: String?,
): Validated =
    TextRules.validate {
        Validated(
            required("name", name, TextRules.NAME_MAX),
            optional("disambiguator", disambiguator, TextRules.DISAMBIGUATOR_MAX),
            optional("description", description, TextRules.LONG_TEXT_MAX),
            tags("types", types, TextRules.TAG_MAX),
            optional("secret", secret, TextRules.LONG_TEXT_MAX),
        )
    }

/** FR-015, FR-013, FR-026: creates a location, at the root or inside [NewLocation.parentId]. */
@Suppress("LongParameterList")
class CreateLocation(
    private val repository: LocationRepository,
    private val indexer: LocationSearchIndexer,
    private val knowledge: LocationCommonKnowledge,
    private val mentions: TextMentions,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val placed: LocationRenamedOrMoved = LocationRenamedOrMoved { },
) {
    /**
     * Throws `InvalidFields`, [LocationNotFound] (unknown parent) or [DuplicateLocationName]. The description and the
     * secret are stored canonical. A location created inside a parent is reported to [placed], as a move into it is.
     */
    operator fun invoke(new: NewLocation): LocationDetails {
        val valid = validate(new.name, new.disambiguator, new.description, new.types, new.secret)
        return transactions.inTransaction {
            new.parentId?.let { repository.requireLocation(it) }
            val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = null)
            if (matches.isNotEmpty()) throw DuplicateLocationName(matches)
            val now = clock.now()
            val id = Uuid.generateV7()
            val location =
                Location(
                    id,
                    valid.name,
                    valid.disambiguator,
                    mentions.sync(id, MentionField.DESCRIPTION, valid.description),
                    valid.types,
                    new.parentId,
                    now,
                    now,
                    mentions.sync(id, MentionField.SECRET, valid.secret),
                )
            repository.insert(location)
            indexer.index(searchDocumentOf(location, knowledge))
            if (new.parentId != null) placed.changed(id)
            repository.detailsOf(location)
        }
    }
}

/** FR-016: a location with its path and contained locations. */
class GetLocation(
    private val repository: LocationRepository,
) {
    /** Throws [LocationNotFound]. */
    operator fun invoke(id: Uuid): LocationDetails = repository.detailsOf(repository.requireLocation(id))
}

/** FR-020: every location as a tree, each level ordered alphabetically ignoring case and accents. */
class LocationTree(
    private val repository: LocationRepository,
) {
    operator fun invoke(): List<LocationNode> {
        val byParent = repository.all().groupBy { it.parentId }

        fun build(parentId: Uuid?): List<LocationNode> =
            byParent[parentId]
                .orEmpty()
                .map { it.toRef() }
                .sortedWith(locationOrder)
                .map { LocationNode(it, build(it.id)) }
        return build(null)
    }
}

/** FR-017, FR-019, FR-013, FR-026: changes values, type tags or the parent (moving the contained locations along). */
@Suppress("LongParameterList")
class UpdateLocation(
    private val repository: LocationRepository,
    private val indexer: LocationSearchIndexer,
    private val knowledge: LocationCommonKnowledge,
    private val mentions: TextMentions,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val renamedOrMoved: LocationRenamedOrMoved,
) {
    /**
     * Throws `InvalidFields`, [LocationNotFound] (location or new parent), [LocationCycle] or
     * [DuplicateLocationName]; nothing changes then. A description or secret that is set is stored canonical and its
     * mentions are synchronised; a rename reaches the texts that mention the location.
     */
    operator fun invoke(
        id: Uuid,
        changes: LocationChanges,
    ): LocationDetails =
        transactions.inTransaction {
            val current = repository.requireLocation(id)
            val valid =
                validate(
                    (changes.name as? Change.Set)?.value ?: current.name,
                    if (changes.disambiguator is Change.Set) changes.disambiguator.value else current.disambiguator,
                    if (changes.description is Change.Set) changes.description.value else current.description,
                    (changes.types as? Change.Set)?.value ?: current.types,
                    if (changes.secret is Change.Set) changes.secret.value else current.secret,
                )
            val parentId = if (changes.parentId is Change.Set) changes.parentId.value else current.parentId
            if (parentId != current.parentId) checkParent(id, parentId)
            if (renamed(current, valid)) {
                val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = id)
                if (matches.isNotEmpty()) throw DuplicateLocationName(matches)
            }
            val updated =
                current.copy(
                    name = valid.name,
                    disambiguator = valid.disambiguator,
                    description = canonical(id, MentionField.DESCRIPTION, changes.description, valid.description),
                    types = valid.types,
                    secret = canonical(id, MentionField.SECRET, changes.secret, valid.secret),
                    parentId = parentId,
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(searchDocumentOf(updated, knowledge))
            if (nameChanged(current, updated)) entityRenamed.renamed(id)
            if (nameChanged(current, updated) || updated.parentId != current.parentId) renamedOrMoved.changed(id)
            repository.detailsOf(updated)
        }

    private fun nameChanged(
        before: Location,
        after: Location,
    ): Boolean = before.name != after.name || before.disambiguator != after.disambiguator

    private fun canonical(
        id: Uuid,
        field: MentionField,
        change: Change<String?>,
        value: String?,
    ): String? = if (change is Change.Set) mentions.sync(id, field, value) else value

    private fun renamed(
        current: Location,
        valid: Validated,
    ): Boolean =
        NameKey.of(current.name) != NameKey.of(valid.name) ||
            current.disambiguator?.let(NameKey::of) != valid.disambiguator?.let(NameKey::of)

    private fun checkParent(
        id: Uuid,
        parentId: Uuid?,
    ) {
        if (parentId == null) return
        repository.requireLocation(parentId)
        val seen = mutableSetOf<Uuid>()
        var ancestor: Uuid? = parentId
        while (ancestor != null && seen.add(ancestor)) {
            if (ancestor == id) throw LocationCycle(id)
            ancestor = repository.find(ancestor)?.parentId
        }
    }
}

/**
 * FR-013 of spec 007: stores a text rewritten because a mention changed (a rename or a deletion), without touching
 * `updatedAt`, and reindexes the location. The links do not change.
 */
class RewriteLocationText(
    private val repository: LocationRepository,
    private val indexer: LocationSearchIndexer,
    private val knowledge: LocationCommonKnowledge,
    private val transactions: TransactionRunner,
) {
    /** Throws [LocationNotFound], or [IllegalArgumentException] for a [field] a location has no text for. */
    operator fun invoke(
        id: Uuid,
        field: MentionField,
        markdown: String,
    ) {
        transactions.inTransaction {
            val current = repository.requireLocation(id)
            val rewritten =
                when (field) {
                    MentionField.DESCRIPTION -> current.copy(description = markdown)
                    MentionField.SECRET -> current.copy(secret = markdown)
                    else -> throw IllegalArgumentException("A location has no text '${field.stored}'")
                }
            repository.update(rewritten)
            indexer.index(searchDocumentOf(rewritten, knowledge))
        }
    }
}

/** FR-018: the type tags already used in the campaign that start with the typed text, at most 20, sorted. */
class SuggestLocationTypes(
    private val repository: LocationRepository,
) {
    operator fun invoke(prefix: String): List<String> {
        val key = NameKey.of(prefix).value
        return repository
            .allTypes()
            .filter { NameKey.of(it).value.startsWith(key) }
            .groupBy { NameKey.of(it) }
            .map { (typeKey, variants) -> typeKey.value to variants.min() }
            .sortedBy { it.first }
            .map { it.second }
            .take(MAX_SUGGESTIONS)
    }
}

/** The locations contained, directly or not, in a location; used by `links` through a port. */
class DescendantsOf(
    private val repository: LocationRepository,
) {
    /** Throws [LocationNotFound]. */
    operator fun invoke(id: Uuid): List<LocationRef> {
        repository.requireLocation(id)
        val byParent = repository.all().groupBy { it.parentId }
        val found = mutableListOf<Location>()
        val pending = ArrayDeque(listOf(id))
        val seen = mutableSetOf(id)
        while (pending.isNotEmpty()) {
            for (child in byParent[pending.removeFirst()].orEmpty()) {
                if (seen.add(child.id)) {
                    found += child
                    pending.addLast(child.id)
                }
            }
        }
        return found.map { it.toRef() }.sortedWith(locationOrder)
    }
}

/**
 * Every location of the campaign with its `parentId` and `updatedAt`, ordered like the tree levels (FR-020); used by
 * `links` through a port to read the "dentro de" relations (spec 010).
 */
class AllLocations(
    private val repository: LocationRepository,
) {
    operator fun invoke(): List<Location> = repository.all().sortedWith(compareBy(locationOrder) { it.toRef() })
}
