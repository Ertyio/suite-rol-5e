// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.npcs.domain.MAX_SUGGESTIONS
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.NpcRef
import io.github.ertyio.suiterol.features.npcs.domain.npcOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives (plan 004 section 2.5). */
class NpcUseCases(
    val create: CreateNpc,
    val get: GetNpc,
    val list: ListNpcs,
    val update: UpdateNpc,
    val roleSuggestions: SuggestNpcRoles,
    val createAtLocation: CreateNpcAtLocation,
)

/** Values of a new NPC; text values are validated and trimmed by [CreateNpc]. */
data class NewNpc(
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    val motivations: String? = null,
    val roles: List<String> = emptyList(),
)

/** Requested changes of an NPC; a [Change.Keep] field is left as it is. */
data class NpcChanges(
    val name: Change<String> = Change.Keep,
    val disambiguator: Change<String?> = Change.Keep,
    val description: Change<String?> = Change.Keep,
    val motivations: Change<String?> = Change.Keep,
    val roles: Change<List<String>> = Change.Keep,
)

private fun NpcRepository.requireNpc(id: Uuid): Npc = find(id) ?: throw NpcNotFound(id)

/** FR-013: the other NPCs that make [name] with [disambiguator] a repeated name. */
private fun NpcRepository.sameNameAs(
    name: String,
    disambiguator: String?,
    except: Uuid?,
): List<NpcRef> {
    val disambiguatorKey = disambiguator?.let { NameKey.of(it) }
    return findByNameKey(NameKey.of(name))
        .filter { it.id != except }
        .filter { disambiguatorKey == null || it.disambiguator?.let(NameKey::of) == disambiguatorKey }
        .map { it.toRef() }
        .sortedWith(npcOrder)
}

private class Validated(
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val motivations: String?,
    val roles: List<String>,
)

private fun validate(
    name: String,
    disambiguator: String?,
    description: String?,
    motivations: String?,
    roles: List<String>,
): Validated =
    TextRules.validate {
        Validated(
            required("name", name, TextRules.NAME_MAX),
            optional("disambiguator", disambiguator, TextRules.DISAMBIGUATOR_MAX),
            optional("description", description, TextRules.LONG_TEXT_MAX),
            optional("motivations", motivations, TextRules.LONG_TEXT_MAX),
            tags("roles", roles, TextRules.TAG_MAX),
        )
    }

/** FR-010, FR-011, FR-013, FR-026: creates an NPC from a name alone or a fuller sheet. */
class CreateNpc(
    private val repository: NpcRepository,
    private val indexer: NpcSearchIndexer,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws `InvalidFields` or [DuplicateNpcName]; nothing is saved then. */
    operator fun invoke(new: NewNpc): Npc {
        val valid = validate(new.name, new.disambiguator, new.description, new.motivations, new.roles)
        return transactions.inTransaction {
            val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = null)
            if (matches.isNotEmpty()) throw DuplicateNpcName(matches)
            val now = clock.now()
            val npc =
                Npc(
                    Uuid.generateV7(),
                    valid.name,
                    valid.disambiguator,
                    valid.description,
                    valid.motivations,
                    valid.roles,
                    now,
                    now,
                )
            repository.insert(npc)
            indexer.index(npc.toSearchDocument())
            npc
        }
    }
}

/** FR-022: creates an NPC and its `FREQUENTS` link to a location in one transaction. */
class CreateNpcAtLocation(
    private val createNpc: CreateNpc,
    private val linker: NpcLocationLinker,
    private val transactions: TransactionRunner,
) {
    /**
     * Throws what [CreateNpc] throws, or what the [NpcLocationLinker] throws (unknown location, failed write); the
     * NPC, its search document and the link are all stored or none is.
     */
    operator fun invoke(
        locationId: Uuid,
        new: NewNpc,
    ): Npc =
        transactions.inTransaction {
            createNpc(new).also { linker.link(it.id, locationId) }
        }
}

/** An NPC with all its values. */
class GetNpc(
    private val repository: NpcRepository,
) {
    /** Throws [NpcNotFound]. */
    operator fun invoke(id: Uuid): Npc = repository.requireNpc(id)
}

/** FR-014: every NPC, ordered alphabetically ignoring case and accents. */
class ListNpcs(
    private val repository: NpcRepository,
) {
    operator fun invoke(): List<NpcRef> = repository.all().map { it.toRef() }.sortedWith(npcOrder)
}

/** FR-010, FR-011, FR-013, FR-026: changes values or roles of an NPC. */
class UpdateNpc(
    private val repository: NpcRepository,
    private val indexer: NpcSearchIndexer,
    private val locationNames: FrequentedLocationNames,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws `InvalidFields`, [NpcNotFound] or [DuplicateNpcName]; nothing changes then. */
    operator fun invoke(
        id: Uuid,
        changes: NpcChanges,
    ): Npc =
        transactions.inTransaction {
            val current = repository.requireNpc(id)
            val valid =
                validate(
                    (changes.name as? Change.Set)?.value ?: current.name,
                    if (changes.disambiguator is Change.Set) changes.disambiguator.value else current.disambiguator,
                    if (changes.description is Change.Set) changes.description.value else current.description,
                    if (changes.motivations is Change.Set) changes.motivations.value else current.motivations,
                    (changes.roles as? Change.Set)?.value ?: current.roles,
                )
            if (renamed(current, valid)) {
                val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = id)
                if (matches.isNotEmpty()) throw DuplicateNpcName(matches)
            }
            val updated =
                current.copy(
                    name = valid.name,
                    disambiguator = valid.disambiguator,
                    description = valid.description,
                    motivations = valid.motivations,
                    roles = valid.roles,
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(updated.toSearchDocument(locationNames.of(id)))
            updated
        }

    private fun renamed(
        current: Npc,
        valid: Validated,
    ): Boolean =
        NameKey.of(current.name) != NameKey.of(valid.name) ||
            current.disambiguator?.let(NameKey::of) != valid.disambiguator?.let(NameKey::of)
}

/** FR-012: the roles already used in the campaign that start with the typed text, at most 20, sorted. */
class SuggestNpcRoles(
    private val repository: NpcRepository,
) {
    operator fun invoke(prefix: String): List<String> {
        val key = NameKey.of(prefix).value
        return repository
            .allRoles()
            .filter { NameKey.of(it).value.startsWith(key) }
            .groupBy { NameKey.of(it) }
            .map { (roleKey, variants) -> roleKey.value to variants.min() }
            .sortedBy { it.first }
            .map { it.second }
            .take(MAX_SUGGESTIONS)
    }
}
