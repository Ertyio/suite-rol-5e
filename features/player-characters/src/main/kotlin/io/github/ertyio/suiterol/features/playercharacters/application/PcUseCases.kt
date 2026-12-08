// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.playercharacters.domain.PcRef
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import io.github.ertyio.suiterol.features.playercharacters.domain.pcOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
@Suppress("LongParameterList")
class PcUseCases(
    val create: CreatePc,
    val get: GetPc,
    val list: ListPcs,
    val update: UpdatePc,
    val rewriteText: RewritePcText,
    val roleSuggestions: SuggestPcRoles,
    val delete: DeletePc,
    val deletionImpact: PcDeletionImpact,
    val setPortrait: SetPcPortrait,
    val removePortrait: RemovePcPortrait,
)

/** Values of a new PC; text values are validated and trimmed by [CreatePc]. */
data class NewPc(
    val name: String,
    val disambiguator: String? = null,
    val player: String? = null,
    val description: String? = null,
    val bonds: String? = null,
    val roles: List<String> = emptyList(),
)

/** Requested changes of a PC; a [Change.Keep] field (or a null [active]) is left as it is. */
data class PcChanges(
    val name: Change<String> = Change.Keep,
    val disambiguator: Change<String?> = Change.Keep,
    val player: Change<String?> = Change.Keep,
    val description: Change<String?> = Change.Keep,
    val bonds: Change<String?> = Change.Keep,
    val roles: Change<List<String>> = Change.Keep,
    val active: Boolean? = null,
)

private fun PcRepository.requirePc(id: Uuid): PlayerCharacter = find(id) ?: throw PcNotFound(id)

private fun PcRepository.sameNameAs(
    name: String,
    disambiguator: String?,
    except: Uuid?,
): List<PcRef> {
    val disambiguatorKey = disambiguator?.let { NameKey.of(it) }
    return findByNameKey(NameKey.of(name))
        .filter { it.id != except }
        .filter { disambiguatorKey == null || it.disambiguator?.let(NameKey::of) == disambiguatorKey }
        .map { it.toRef() }
        .sortedWith(pcOrder)
}

private class Validated(
    val name: String,
    val disambiguator: String?,
    val player: String?,
    val description: String?,
    val bonds: String?,
    val roles: List<String>,
)

@Suppress("LongParameterList")
private fun validate(
    name: String,
    disambiguator: String?,
    player: String?,
    description: String?,
    bonds: String?,
    roles: List<String>,
): Validated =
    TextRules.validate {
        Validated(
            required("name", name, TextRules.NAME_MAX),
            optional("disambiguator", disambiguator, TextRules.DISAMBIGUATOR_MAX),
            optional("player", player, TextRules.NAME_MAX),
            optional("description", description, TextRules.LONG_TEXT_MAX),
            optional("bonds", bonds, TextRules.LONG_TEXT_MAX),
            tags("roles", roles, TextRules.TAG_MAX),
        )
    }

/** FR-001, FR-023: creates an active PC from a name alone or a fuller sheet. */
class CreatePc(
    private val repository: PcRepository,
    private val indexer: PcSearchIndexer,
    private val mentions: TextMentions,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws `InvalidFields` or [DuplicatePcName]; nothing is saved then. The description and bonds are canonical. */
    operator fun invoke(new: NewPc): PlayerCharacter {
        val valid = validate(new.name, new.disambiguator, new.player, new.description, new.bonds, new.roles)
        return transactions.inTransaction {
            val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = null)
            if (matches.isNotEmpty()) throw DuplicatePcName(matches)
            val now = clock.now()
            val id = Uuid.generateV7()
            val pc =
                PlayerCharacter(
                    id,
                    valid.name,
                    valid.disambiguator,
                    valid.player,
                    mentions.sync(id, MentionField.DESCRIPTION, valid.description),
                    mentions.sync(id, MentionField.BONDS, valid.bonds),
                    active = true,
                    createdAt = now,
                    updatedAt = now,
                    roles = valid.roles,
                )
            repository.insert(pc)
            indexer.index(pc.toSearchDocument())
            pc
        }
    }
}

/** A PC with all its values. */
class GetPc(
    private val repository: PcRepository,
) {
    /** Throws [PcNotFound]. */
    operator fun invoke(id: Uuid): PlayerCharacter = repository.requirePc(id)
}

/** FR-002: every PC, active or not, ordered alphabetically ignoring case and accents. */
class ListPcs(
    private val repository: PcRepository,
) {
    operator fun invoke(): List<PcRef> = repository.all().map { it.toRef() }.sortedWith(pcOrder)
}

/** FR-001, FR-003, FR-023: changes values of a PC, including whether it is active. */
@Suppress("LongParameterList")
class UpdatePc(
    private val repository: PcRepository,
    private val indexer: PcSearchIndexer,
    private val organizationNames: PcOrganizationNames,
    private val locationNames: PcLocationNames,
    private val mentions: TextMentions,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields`, [PcNotFound] or [DuplicatePcName]; nothing changes then. A description or bonds text
     * that is set is stored canonical and its mentions are synchronised; a rename reaches the texts that mention it.
     */
    operator fun invoke(
        id: Uuid,
        changes: PcChanges,
    ): PlayerCharacter =
        transactions.inTransaction {
            val current = repository.requirePc(id)
            val valid =
                validate(
                    (changes.name as? Change.Set)?.value ?: current.name,
                    if (changes.disambiguator is Change.Set) changes.disambiguator.value else current.disambiguator,
                    if (changes.player is Change.Set) changes.player.value else current.player,
                    if (changes.description is Change.Set) changes.description.value else current.description,
                    if (changes.bonds is Change.Set) changes.bonds.value else current.bonds,
                    (changes.roles as? Change.Set)?.value ?: current.roles,
                )
            if (renamed(current, valid)) {
                val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = id)
                if (matches.isNotEmpty()) throw DuplicatePcName(matches)
            }
            val updated =
                current.copy(
                    name = valid.name,
                    disambiguator = valid.disambiguator,
                    player = valid.player,
                    description = canonical(id, MentionField.DESCRIPTION, changes.description, valid.description),
                    bonds = canonical(id, MentionField.BONDS, changes.bonds, valid.bonds),
                    roles = valid.roles,
                    active = changes.active ?: current.active,
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(updated.toSearchDocument(organizationNames.of(id), locationNames.of(id)))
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
        current: PlayerCharacter,
        valid: Validated,
    ): Boolean =
        NameKey.of(current.name) != NameKey.of(valid.name) ||
            current.disambiguator?.let(NameKey::of) != valid.disambiguator?.let(NameKey::of)
}

/**
 * FR-013 of spec 007: stores a text rewritten because a mention changed (a rename or a deletion), without touching
 * `updatedAt`, and reindexes the PC. The links do not change.
 */
class RewritePcText(
    private val repository: PcRepository,
    private val indexer: PcSearchIndexer,
    private val organizationNames: PcOrganizationNames,
    private val locationNames: PcLocationNames,
    private val transactions: TransactionRunner,
) {
    /** Throws [PcNotFound], or [IllegalArgumentException] for a [field] a PC has no text for. */
    operator fun invoke(
        id: Uuid,
        field: MentionField,
        markdown: String,
    ) {
        transactions.inTransaction {
            val current = repository.requirePc(id)
            val rewritten =
                when (field) {
                    MentionField.DESCRIPTION -> current.copy(description = markdown)
                    MentionField.BONDS -> current.copy(bonds = markdown)
                    else -> throw IllegalArgumentException("A PC has no text '${field.stored}'")
                }
            repository.update(rewritten)
            indexer.index(rewritten.toSearchDocument(organizationNames.of(id), locationNames.of(id)))
        }
    }
}

/** Spec 008 FR-005: the roles of PCs and NPCs that start with the typed text, at most 20, sorted. */
class SuggestPcRoles(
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

/** The suggestion limit of roles (plan 004 section 2.6). */
const val MAX_SUGGESTIONS = 20

/**
 * Spec 012 FR-006, FR-008: sets or replaces the portrait of a PC with an image of the campaign. It does not change
 * `updatedAt` and does not reindex: the portrait is no text of the PC.
 */
class SetPcPortrait(
    private val repository: PcRepository,
    private val images: PortraitImages,
    private val transactions: TransactionRunner,
) {
    /** Throws [PcNotFound] or [PortraitImageNotFound]; nothing changes then. */
    operator fun invoke(
        id: Uuid,
        imageId: Uuid,
    ) {
        transactions.inTransaction {
            repository.requirePc(id)
            if (!images.exists(imageId)) throw PortraitImageNotFound(imageId)
            repository.setPortrait(id, imageId)
        }
    }
}

/** Spec 012 FR-009: removes the portrait of a PC; a PC without one is not an error. */
class RemovePcPortrait(
    private val repository: PcRepository,
    private val transactions: TransactionRunner,
) {
    /** Throws [PcNotFound]. */
    operator fun invoke(id: Uuid) {
        transactions.inTransaction {
            repository.requirePc(id)
            repository.setPortrait(id, null)
        }
    }
}
