// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.AttitudeOfNpc
import io.github.ertyio.suiterol.features.links.domain.AttitudeTowardsPc
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.NOTE_MAX
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

private const val VALUE_MAX = 20

/** FR-010: an NPC's attitude towards a PC, one per pair; setting it again replaces the value and the note. */
class SetAttitude(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val relationsChanged: RelationsChanged,
) {
    /**
     * A [note] without a [value] (or no value at all) throws `InvalidFields` on `value`; a note over 500 characters
     * on `note`. Throws [EntityNotFound] when the NPC or the PC does not exist. Nothing is stored then.
     */
    operator fun invoke(
        npcId: Uuid,
        pcId: Uuid,
        value: AttitudeValue?,
        note: String?,
    ): AttitudeOfNpc {
        val text =
            TextRules.validate {
                required("value", value?.name.orEmpty(), VALUE_MAX)
                optional("note", note, NOTE_MAX)
            }
        val attitude = checkNotNull(value)
        return transactions.inTransaction {
            directory.require(npcRef(npcId))
            val pc = directory.require(pcRef(pcId))
            val existing = repository.find(LinkKind.ATTITUDE_TOWARDS, npcId, pcId)
            val linkId = existing?.id ?: Uuid.generateV7()
            if (existing != null) {
                repository.updateAttitude(linkId, attitude.name, text)
            } else {
                val npc = npcRef(npcId)
                repository.insertIfAbsent(
                    Link(linkId, LinkKind.ATTITUDE_TOWARDS, npc, pcRef(pcId), clock.now(), attitude.name, text),
                )
            }
            relationsChanged.changed(npcRef(npcId), pc.ref)
            AttitudeOfNpc(linkId, pc, attitude, text)
        }
    }
}

/** FR-010: "Sin indicar" deletes the link, its note and its highlights; one that does not exist changes nothing. */
class RemoveAttitude(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val relationsChanged: RelationsChanged,
) {
    operator fun invoke(
        npcId: Uuid,
        pcId: Uuid,
    ) {
        transactions.inTransaction {
            if (repository.delete(LinkKind.ATTITUDE_TOWARDS, npcId, pcId)) {
                relationsChanged.changed(npcRef(npcId), pcRef(pcId))
            }
        }
    }
}

/** FR-011: the attitudes of an NPC, those towards active PCs first, each group by PC name. */
class AttitudesOfNpc(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the NPC does not exist. */
    operator fun invoke(npcId: Uuid): List<AttitudeOfNpc> {
        directory.require(npcRef(npcId))
        return repository
            .fromSource(LinkKind.ATTITUDE_TOWARDS, npcId)
            .mapNotNull { link ->
                directory.summary(link.target)?.let { AttitudeOfNpc(link.id, it, link.value(), link.note) }
            }.sortedWith(compareBy<AttitudeOfNpc> { it.pc.inactive }.thenBy(summaryOrder) { it.pc })
    }
}

/** FR-004: the attitudes towards a PC, by NPC name, each with the PC's highlight. */
class AttitudesTowardsPc(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the PC does not exist. */
    operator fun invoke(pcId: Uuid): List<AttitudeTowardsPc> {
        directory.require(pcRef(pcId))
        val highlighted = repository.highlighted(pcId)
        return repository
            .toTargets(LinkKind.ATTITUDE_TOWARDS, listOf(pcId))
            .mapNotNull { link ->
                directory.summary(link.source)?.let {
                    AttitudeTowardsPc(link.id, it, link.value(), link.note, link.id in highlighted)
                }
            }.sortedWith(compareBy(summaryOrder) { it.npc })
    }
}

private fun Link.value(): AttitudeValue = AttitudeValue.valueOf(checkNotNull(attitude) { "no attitude" })
