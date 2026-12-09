// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.application

import io.github.ertyio.suiterol.core.entitygraph.EntityDescriber
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClass
import kotlin.uuid.Uuid

/** Describes classes to the rest of the system (ADR-0009): summary and search document, with the block's text. */
class CharacterClassDescriber(
    private val repository: CharacterClassRepository,
    private val knowledge: CharacterClassCommonKnowledge,
) : EntityDescriber {
    override val type: EntityType = EntityType.CHARACTER_CLASS

    override val porting: PortableContributor = CharacterClassPorting(repository)

    override fun summary(id: Uuid): EntitySummary? =
        repository.find(id)?.let {
            EntitySummary(EntityRef(EntityType.CHARACTER_CLASS, it.id), it.name, updatedAt = it.updatedAt)
        }

    override fun searchDocument(id: Uuid): SearchDocument? =
        repository.find(id)?.let { searchDocumentOf(it, knowledge) }
}

/** The search document of [characterClass] with its block read through [knowledge]. */
internal fun searchDocumentOf(
    characterClass: CharacterClass,
    knowledge: CharacterClassCommonKnowledge,
): SearchDocument =
    characterClass.toSearchDocument(knowledge.text(characterClass.id), knowledge.emphasis(characterClass.id))
