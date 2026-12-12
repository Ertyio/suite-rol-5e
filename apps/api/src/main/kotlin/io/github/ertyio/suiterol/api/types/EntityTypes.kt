// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api.types

import io.github.ertyio.suiterol.adapters.markdown.MarkdownPlainText
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeDefinition
import io.github.ertyio.suiterol.core.entitygraph.EntityTypeRegistry
import java.lang.reflect.Proxy

/**
 * Every entity type, one line each (spec 015 FR-002). The order is the one in which an import writes the entities: the
 * contributors of a package follow it.
 */
internal val ENTITY_TYPES: List<EntityTypeWiring<*>> =
    listOf(
        CharacterClassWiring,
        LocationWiring,
        OrganizationWiring,
        NpcWiring,
        PcWiring,
        InformationWiring,
        WorldConceptWiring,
        ItemWiring,
    )

/** How one entity type is wired; [U] is the use cases of the feature that owns it. */
internal interface EntityTypeWiring<out U : Any> {
    /** The type of the definitions that this wiring builds. */
    val type: EntityType

    /**
     * The definition and the use cases over an open campaign. The wiring is circular, so nothing of [context] that it
     * reads lazily can be used before the whole campaign is wired: only inside the ports.
     */
    fun wire(context: CampaignContext): WiredEntityType<U>

    /** The definition without a campaign: it declares and checks, but reading or writing an entity fails. */
    fun detached(plainText: MarkdownPlainText): EntityTypeDefinition
}

/** The [definition] and the [useCases] of an entity type over an open campaign. */
internal class WiredEntityType<out U : Any>(
    val definition: EntityTypeDefinition,
    val useCases: U,
)

/** The entity types of [wirings] over the campaign of a [CampaignContext]. */
internal class WiredEntityTypes(
    wirings: List<EntityTypeWiring<*>>,
    context: CampaignContext,
) {
    private val wired: Map<EntityTypeWiring<*>, WiredEntityType<*>> = wirings.associateWith { it.wire(context) }

    /** The definitions over the open campaign. */
    val registry = EntityTypeRegistry(wired.values.map { it.definition })

    /** The use cases that [wiring] built. */
    @Suppress("UNCHECKED_CAST") // `wired` pairs each wiring with the result of its own `wire`.
    fun <U : Any> useCasesOf(wiring: EntityTypeWiring<U>): U = wired.getValue(wiring).useCases as U
}

/**
 * Throws, naming the type, when a type has no wiring in [wirings] or more than one (FR-002). It reads only the types:
 * building the definitions loads the classes of every feature, which would delay the start (NFR-005).
 */
internal fun requireOneOfEachType(wirings: List<EntityTypeWiring<*>>) =
    EntityTypeRegistry.requireOneOfEach(wirings.map { it.type })

/** The definitions of [wirings] without a campaign. */
internal fun detachedRegistry(wirings: List<EntityTypeWiring<*>>): EntityTypeRegistry {
    val plainText = MarkdownPlainText()
    return EntityTypeRegistry(wirings.map { it.detached(plainText) })
}

/** A [T] that fails when used, for what has no campaign. */
internal inline fun <reified T : Any> unavailable(): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        error("${method.name} needs a campaign")
    } as T

/** The use case of a detached definition. */
internal fun noUseCase(): Nothing = error("a detached definition has no campaign")
