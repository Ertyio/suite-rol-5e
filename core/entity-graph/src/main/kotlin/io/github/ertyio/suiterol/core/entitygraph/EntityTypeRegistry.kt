// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/**
 * The definition of every [EntityType] (spec 015 FR-002). Creating it throws [IllegalArgumentException], naming the
 * type, when one has no definition or more than one.
 */
class EntityTypeRegistry(
    definitions: List<EntityTypeDefinition>,
) {
    /** Every definition, in registration order. */
    val all: List<EntityTypeDefinition> = definitions.toList()

    private val byType: Map<EntityType, EntityTypeDefinition> = all.associateBy { it.type }

    init {
        requireOneOfEach(all.map { it.type })
    }

    /** The definition of [type]. */
    operator fun get(type: EntityType): EntityTypeDefinition = byType.getValue(type)

    companion object {
        /**
         * The check of a registry over the [types] of its definitions, for whoever knows them before building the
         * definitions: throws [IllegalArgumentException] unless every [EntityType] is there exactly once.
         */
        fun requireOneOfEach(types: List<EntityType>) {
            val missing = EntityType.entries - types.toSet()
            require(missing.isEmpty()) { "Entity types without a definition: ${missing.joinToString()}" }
            val repeated = EntityType.entries.filter { type -> types.count { it == type } > 1 }
            require(repeated.isEmpty()) { "Entity types with more than one definition: ${repeated.joinToString()}" }
        }
    }
}
