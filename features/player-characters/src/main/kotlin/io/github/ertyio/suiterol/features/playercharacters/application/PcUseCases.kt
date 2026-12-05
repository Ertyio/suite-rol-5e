// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.playercharacters.domain.PcRef
import io.github.ertyio.suiterol.features.playercharacters.domain.PlayerCharacter
import io.github.ertyio.suiterol.features.playercharacters.domain.pcOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
class PcUseCases(
    val create: CreatePc,
    val get: GetPc,
    val list: ListPcs,
    val update: UpdatePc,
)

/** Values of a new PC; text values are validated and trimmed by [CreatePc]. */
data class NewPc(
    val name: String,
    val disambiguator: String? = null,
    val player: String? = null,
    val description: String? = null,
    val bonds: String? = null,
)

/** Requested changes of a PC; a [Change.Keep] field (or a null [active]) is left as it is. */
data class PcChanges(
    val name: Change<String> = Change.Keep,
    val disambiguator: Change<String?> = Change.Keep,
    val player: Change<String?> = Change.Keep,
    val description: Change<String?> = Change.Keep,
    val bonds: Change<String?> = Change.Keep,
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
)

private fun validate(
    name: String,
    disambiguator: String?,
    player: String?,
    description: String?,
    bonds: String?,
): Validated =
    TextRules.validate {
        Validated(
            required("name", name, TextRules.NAME_MAX),
            optional("disambiguator", disambiguator, TextRules.DISAMBIGUATOR_MAX),
            optional("player", player, TextRules.NAME_MAX),
            optional("description", description, TextRules.LONG_TEXT_MAX),
            optional("bonds", bonds, TextRules.LONG_TEXT_MAX),
        )
    }

/** FR-001, FR-023: creates an active PC from a name alone or a fuller sheet. */
class CreatePc(
    private val repository: PcRepository,
    private val indexer: PcSearchIndexer,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws `InvalidFields` or [DuplicatePcName]; nothing is saved then. */
    operator fun invoke(new: NewPc): PlayerCharacter {
        val valid = validate(new.name, new.disambiguator, new.player, new.description, new.bonds)
        return transactions.inTransaction {
            val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = null)
            if (matches.isNotEmpty()) throw DuplicatePcName(matches)
            val now = clock.now()
            val pc =
                PlayerCharacter(
                    Uuid.generateV7(),
                    valid.name,
                    valid.disambiguator,
                    valid.player,
                    valid.description,
                    valid.bonds,
                    active = true,
                    createdAt = now,
                    updatedAt = now,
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
class UpdatePc(
    private val repository: PcRepository,
    private val indexer: PcSearchIndexer,
    private val organizationNames: PcOrganizationNames,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /** Throws `InvalidFields`, [PcNotFound] or [DuplicatePcName]; nothing changes then. */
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
                    description = valid.description,
                    bonds = valid.bonds,
                    active = changes.active ?: current.active,
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(updated.toSearchDocument(organizationNames.of(id)))
            updated
        }

    private fun renamed(
        current: PlayerCharacter,
        valid: Validated,
    ): Boolean =
        NameKey.of(current.name) != NameKey.of(valid.name) ||
            current.disambiguator?.let(NameKey::of) != valid.disambiguator?.let(NameKey::of)
}
