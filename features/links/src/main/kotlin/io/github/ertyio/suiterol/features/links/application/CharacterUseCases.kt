// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.links.domain.FrequentedLocation
import io.github.ertyio.suiterol.features.links.domain.KnowledgeSources
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.PcAtLocation
import io.github.ertyio.suiterol.features.links.domain.summaryOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Spec 008 FR-007: a PC knows a location; adding it again changes nothing. */
class AddPcFrequents(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val frequentsChanged: FrequentsChanged,
    private val relationsChanged: RelationsChanged,
) {
    /** Throws [EntityNotFound] when the PC or the location does not exist; nothing is stored then. */
    operator fun invoke(
        pcId: Uuid,
        locationId: Uuid,
    ) {
        transactions.inTransaction {
            directory.require(pcRef(pcId))
            directory.require(locationRef(locationId))
            val link = Link(Uuid.generateV7(), LinkKind.FREQUENTS, pcRef(pcId), locationRef(locationId), clock.now())
            if (repository.insertIfAbsent(link)) {
                frequentsChanged.changed(pcRef(pcId))
                relationsChanged.changed(pcRef(pcId), locationRef(locationId))
            }
        }
    }
}

/** Spec 008 FR-007: a PC no longer knows a location; removing a link that does not exist changes nothing. */
class RemovePcFrequents(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val frequentsChanged: FrequentsChanged,
    private val relationsChanged: RelationsChanged,
) {
    operator fun invoke(
        pcId: Uuid,
        locationId: Uuid,
    ) {
        transactions.inTransaction {
            if (repository.delete(LinkKind.FREQUENTS, pcId, locationId)) {
                frequentsChanged.changed(pcRef(pcId))
                relationsChanged.changed(pcRef(pcId), locationRef(locationId))
            }
        }
    }
}

/** Spec 008 FR-007: the locations a PC knows, each with its path, ordered alphabetically by location. */
class PcFrequents(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /** Throws [EntityNotFound] when the PC does not exist. */
    operator fun invoke(pcId: Uuid): List<FrequentedLocation> {
        directory.require(pcRef(pcId))
        return repository
            .fromSource(LinkKind.FREQUENTS, pcId)
            .mapNotNull { directory.summary(it.target) }
            .map { FrequentedLocation(it, tree.path(it.ref.id)) }
            .sortedWith(compareBy(summaryOrder) { it.location })
    }
}

/** Spec 008 FR-007: the PCs that know a location or one below it, each once, to rebuild their search documents. */
class PcsOfLocation(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /** Throws [EntityNotFound] when the location does not exist. */
    operator fun invoke(locationId: Uuid): List<EntitySummary> {
        val opened = directory.require(locationRef(locationId))
        return repository
            .toTargets(LinkKind.FREQUENTS, tree.relativePaths(opened, includeContained = true).keys)
            .filter { it.source.type == EntityType.PC }
            .mapNotNull { directory.summary(it.source) }
            .distinctBy { it.ref.id }
    }
}

/** Spec 011 FR-010: the PCs that know a location and, on request, those of the locations below it. */
class PcsAtLocation(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val tree: LocationTree,
) {
    /**
     * Each PC appears once per location it knows, ordered by PC name, then relative path, then location id. Throws
     * [EntityNotFound] when the location does not exist.
     */
    operator fun invoke(
        locationId: Uuid,
        includeContained: Boolean,
    ): List<PcAtLocation> {
        val opened = directory.require(locationRef(locationId))
        val relativePaths = tree.relativePaths(opened, includeContained)
        return repository
            .toTargets(LinkKind.FREQUENTS, relativePaths.keys)
            .filter { it.source.type == EntityType.PC }
            .mapNotNull { link ->
                val (location, relative) = relativePaths.getValue(link.target.id)
                directory.summary(link.source)?.let { PcAtLocation(it, location, relative) }
            }.sortedWith(
                compareBy<PcAtLocation, EntitySummary>(summaryOrder) { it.pc }
                    .thenBy { entry -> entry.relativePath.joinToString("/") { it.name.lowercase() } }
                    .thenBy {
                        it.location.ref.id
                            .toString()
                    },
            )
    }
}

private fun EntityRef.requireCharacter() =
    require(type == EntityType.PC || type == EntityType.NPC) { "Only a PC or an NPC has a class: $type" }

/** Spec 008 FR-006: a PC or an NPC has a class or trade; adding it again changes nothing. */
class SetClass(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val relationsChanged: RelationsChanged,
) {
    /** Throws [EntityNotFound] when the character or the class does not exist; nothing is stored then. */
    operator fun invoke(
        character: EntityRef,
        classId: Uuid,
    ) {
        character.requireCharacter()
        transactions.inTransaction {
            directory.require(character)
            val target = directory.require(characterClassRef(classId)).ref
            val link = Link(Uuid.generateV7(), LinkKind.HAS_CLASS, character, target, clock.now())
            if (repository.insertIfAbsent(link)) relationsChanged.changed(character, target)
        }
    }
}

/** Spec 008 FR-006: a PC or an NPC loses a class or trade; only the link goes, never the class. */
class UnsetClass(
    private val repository: LinkRepository,
    private val transactions: TransactionRunner,
    private val relationsChanged: RelationsChanged,
) {
    operator fun invoke(
        character: EntityRef,
        classId: Uuid,
    ) {
        character.requireCharacter()
        transactions.inTransaction {
            if (repository.delete(LinkKind.HAS_CLASS, character.id, classId)) {
                relationsChanged.changed(character, characterClassRef(classId))
            }
        }
    }
}

/** Spec 008 FR-006: the classes and trades of a PC or an NPC, alphabetically. */
class ClassesOf(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** Throws [EntityNotFound] when the character does not exist. */
    operator fun invoke(character: EntityRef): List<EntitySummary> {
        character.requireCharacter()
        directory.require(character)
        return repository
            .fromSource(LinkKind.HAS_CLASS, character.id)
            .mapNotNull { directory.summary(it.target) }
            .sortedWith(summaryOrder)
    }
}

/**
 * Spec 017 FR-020: the name of each class or trade of every character of one type, as (character id, class name)
 * pairs and in one pass, for the "Rol" filter. A class without a name in the directory is left out.
 */
class ClassNamesOfCharacters(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    operator fun invoke(characterType: EntityType): List<Pair<Uuid, String>> {
        EntityRef(characterType, Uuid.NIL).requireCharacter()
        val links = repository.ofKinds(setOf(LinkKind.HAS_CLASS), null).filter { it.source.type == characterType }
        val names = links.map { it.target }.distinct().associateWith { directory.summary(it)?.name }
        return links.mapNotNull { link -> names[link.target]?.let { link.source.id to it } }
    }
}

/** Spec 008 FR-002: the PCs and NPCs that have a class or trade ("La tienen"), alphabetically. */
class ClassHolders(
    private val repository: LinkRepository,
    private val directory: EntityDirectory,
) {
    /** The type of each holder is in `ref.type`. Throws [EntityNotFound] when the class does not exist. */
    operator fun invoke(classId: Uuid): List<EntitySummary> {
        directory.require(characterClassRef(classId))
        return repository
            .toTargets(LinkKind.HAS_CLASS, listOf(classId))
            .mapNotNull { directory.summary(it.source) }
            .sortedWith(summaryOrder)
    }
}

/**
 * Spec 008 FR-012, FR-013: what a PC is related to that can carry common knowledge, as ids in the order the links
 * were made: its organizations, the locations it knows and its classes.
 */
class KnowledgeSourcesOf(
    private val repository: LinkRepository,
) {
    operator fun invoke(pcId: Uuid): KnowledgeSources {
        fun targets(kind: LinkKind) =
            repository
                .fromSource(kind, pcId)
                .sortedBy { it.createdAt }
                .map { it.target.id }
        return KnowledgeSources(
            targets(LinkKind.MEMBER_OF),
            targets(LinkKind.FREQUENTS),
            targets(LinkKind.HAS_CLASS),
        )
    }
}
