// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.npcs.domain.DimensionFilter
import io.github.ertyio.suiterol.features.npcs.domain.MAX_SUGGESTIONS
import io.github.ertyio.suiterol.features.npcs.domain.NarrativeStatus
import io.github.ertyio.suiterol.features.npcs.domain.Npc
import io.github.ertyio.suiterol.features.npcs.domain.NpcRef
import io.github.ertyio.suiterol.features.npcs.domain.PartyStance
import io.github.ertyio.suiterol.features.npcs.domain.npcOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives (plan 004 section 2.5). */
@Suppress("LongParameterList")
class NpcUseCases(
    val create: CreateNpc,
    val get: GetNpc,
    val list: ListNpcs,
    val update: UpdateNpc,
    val roleSuggestions: SuggestNpcRoles,
    val createAtLocation: CreateNpcAtLocation,
    val rewriteText: RewriteNpcText,
    val delete: DeleteNpc,
    val deletionImpact: NpcDeletionImpact,
    val setPortrait: SetNpcPortrait,
    val removePortrait: RemoveNpcPortrait,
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
    val partyStance: Change<PartyStance?> = Change.Keep,
    val narrativeStatus: Change<NarrativeStatus?> = Change.Keep,
    val secret: Change<String?> = Change.Keep,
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
    val secret: String?,
)

/** Trims and checks the texts of [raw] (a [Validated] holding untrimmed values). */
private fun validate(raw: Validated): Validated =
    TextRules.validate {
        Validated(
            required("name", raw.name, TextRules.NAME_MAX),
            optional("disambiguator", raw.disambiguator, TextRules.DISAMBIGUATOR_MAX),
            optional("description", raw.description, TextRules.LONG_TEXT_MAX),
            optional("motivations", raw.motivations, TextRules.LONG_TEXT_MAX),
            tags("roles", raw.roles, TextRules.TAG_MAX),
            optional("secret", raw.secret, TextRules.LONG_TEXT_MAX),
        )
    }

/** FR-010, FR-011, FR-013, FR-026: creates an NPC from a name alone or a fuller sheet. */
class CreateNpc(
    private val repository: NpcRepository,
    private val indexer: NpcSearchIndexer,
    private val mentions: TextMentions,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws `InvalidFields` or [DuplicateNpcName]; nothing is saved then. The description is stored canonical. */
    operator fun invoke(new: NewNpc): Npc {
        val valid = validate(Validated(new.name, new.disambiguator, new.description, new.motivations, new.roles, null))
        return transactions.inTransaction {
            val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = null)
            if (matches.isNotEmpty()) throw DuplicateNpcName(matches)
            val now = clock.now()
            val id = Uuid.generateV7()
            val npc =
                Npc(
                    id,
                    valid.name,
                    valid.disambiguator,
                    mentions.sync(id, MentionField.DESCRIPTION, valid.description),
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

/** FR-008, FR-009, FR-014: the NPCs matching both filters, ordered alphabetically ignoring case and accents. */
class ListNpcs(
    private val repository: NpcRepository,
) {
    operator fun invoke(
        partyStance: DimensionFilter<PartyStance> = DimensionFilter.any(),
        narrativeStatus: DimensionFilter<NarrativeStatus> = DimensionFilter.any(),
    ): List<NpcRef> =
        repository
            .all()
            .filter { partyStance.accepts(it.partyStance) && narrativeStatus.accepts(it.narrativeStatus) }
            .map { it.toRef() }
            .sortedWith(npcOrder)
}

/** FR-010, FR-011, FR-013, FR-026: changes values or roles of an NPC. */
@Suppress("LongParameterList")
class UpdateNpc(
    private val repository: NpcRepository,
    private val indexer: NpcSearchIndexer,
    private val locationNames: FrequentedLocationNames,
    private val organizationNames: MemberOrganizationNames,
    private val mentions: TextMentions,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields`, [NpcNotFound] or [DuplicateNpcName]; nothing changes then. A description or secret
     * that is set is stored canonical and its mentions are synchronised; a rename reaches the texts that mention it.
     */
    operator fun invoke(
        id: Uuid,
        changes: NpcChanges,
    ): Npc =
        transactions.inTransaction {
            val current = repository.requireNpc(id)
            val valid =
                validate(
                    Validated(
                        (changes.name as? Change.Set)?.value ?: current.name,
                        if (changes.disambiguator is Change.Set) changes.disambiguator.value else current.disambiguator,
                        if (changes.description is Change.Set) changes.description.value else current.description,
                        if (changes.motivations is Change.Set) changes.motivations.value else current.motivations,
                        (changes.roles as? Change.Set)?.value ?: current.roles,
                        if (changes.secret is Change.Set) changes.secret.value else current.secret,
                    ),
                )
            if (renamed(current, valid)) {
                val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = id)
                if (matches.isNotEmpty()) throw DuplicateNpcName(matches)
            }
            val updated =
                current.copy(
                    name = valid.name,
                    disambiguator = valid.disambiguator,
                    description = canonical(id, MentionField.DESCRIPTION, changes.description, valid.description),
                    motivations = valid.motivations,
                    roles = valid.roles,
                    secret = canonical(id, MentionField.SECRET, changes.secret, valid.secret),
                    partyStance =
                        if (changes.partyStance is Change.Set) changes.partyStance.value else current.partyStance,
                    narrativeStatus =
                        if (changes.narrativeStatus is Change.Set) {
                            changes.narrativeStatus.value
                        } else {
                            current.narrativeStatus
                        },
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(updated.toSearchDocument(locationNames.of(id), organizationNames.of(id)))
            if (current.name != updated.name || current.disambiguator != updated.disambiguator) {
                entityRenamed.renamed(id)
            }
            updated
        }

    private fun canonical(
        id: Uuid,
        field: MentionField,
        change: Change<String?>,
        value: String?,
    ): String? = if (change is Change.Set) mentions.sync(id, field, value) else value

    private fun renamed(
        current: Npc,
        valid: Validated,
    ): Boolean =
        NameKey.of(current.name) != NameKey.of(valid.name) ||
            current.disambiguator?.let(NameKey::of) != valid.disambiguator?.let(NameKey::of)
}

/**
 * FR-013 of spec 007: stores a text rewritten because a mention changed (a rename or a deletion), without touching
 * `updatedAt`, and reindexes the NPC. The links do not change.
 */
class RewriteNpcText(
    private val repository: NpcRepository,
    private val indexer: NpcSearchIndexer,
    private val locationNames: FrequentedLocationNames,
    private val organizationNames: MemberOrganizationNames,
    private val transactions: TransactionRunner,
) {
    /** Throws [NpcNotFound], or [IllegalArgumentException] for a [field] an NPC has no text for. */
    operator fun invoke(
        id: Uuid,
        field: MentionField,
        markdown: String,
    ) {
        transactions.inTransaction {
            val current = repository.requireNpc(id)
            val rewritten =
                when (field) {
                    MentionField.DESCRIPTION -> current.copy(description = markdown)
                    MentionField.SECRET -> current.copy(secret = markdown)
                    else -> throw IllegalArgumentException("An NPC has no text '${field.stored}'")
                }
            repository.update(rewritten)
            indexer.index(rewritten.toSearchDocument(locationNames.of(id), organizationNames.of(id)))
        }
    }
}

/**
 * FR-012: the roles already used in the campaign, by NPCs and PCs, that start with the typed text, at most 20, sorted
 * (spec 008 FR-005).
 */
class SuggestNpcRoles(
    private val roles: CampaignRoles,
) {
    operator fun invoke(prefix: String): List<String> {
        val key = NameKey.of(prefix).value
        return roles
            .all()
            .filter { NameKey.of(it).value.startsWith(key) }
            .groupBy { NameKey.of(it) }
            .map { (roleKey, variants) -> roleKey.value to variants.min() }
            .sortedBy { it.first }
            .map { it.second }
            .take(MAX_SUGGESTIONS)
    }
}

/**
 * Spec 012 FR-006, FR-008: sets or replaces the portrait of an NPC with an image of the campaign. It does not change
 * `updatedAt` and does not reindex: the portrait is no text of the NPC.
 */
class SetNpcPortrait(
    private val repository: NpcRepository,
    private val images: PortraitImages,
    private val transactions: TransactionRunner,
) {
    /** Throws [NpcNotFound] or [PortraitImageNotFound]; nothing changes then. */
    operator fun invoke(
        id: Uuid,
        imageId: Uuid,
    ) {
        transactions.inTransaction {
            repository.requireNpc(id)
            if (!images.exists(imageId)) throw PortraitImageNotFound(imageId)
            repository.setPortrait(id, imageId)
        }
    }
}

/** Spec 012 FR-009: removes the portrait of an NPC; an NPC without one is not an error. */
class RemoveNpcPortrait(
    private val repository: NpcRepository,
    private val transactions: TransactionRunner,
) {
    /** Throws [NpcNotFound]. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            repository.requireNpc(id)
            repository.setPortrait(id, null)
        }
    }
}
