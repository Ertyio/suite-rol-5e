// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchDocument
import io.github.ertyio.suiterol.core.entitygraph.SearchField
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A non-player character of the campaign; only [name] is required and [roles] are free tags (FR-010, FR-011). */
data class Npc(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val motivations: String?,
    val roles: List<String>,
    val createdAt: Instant,
    val updatedAt: Instant,
    /** How the NPC relates to the party; null is "Sin indicar" (FR-006, FR-007). */
    val partyStance: PartyStance? = null,
    /** What is narratively true of the NPC now; null is "Sin indicar" (FR-006, FR-007). */
    val narrativeStatus: NarrativeStatus? = null,
    /** The secret part, stored apart from the description (FR-017). */
    val secret: String? = null,
    /** The image of the NPC's portrait, if any (spec 012); the general update never changes it. */
    val portraitImageId: Uuid? = null,
) {
    /** The reference shown in lists and in `duplicate-name` problems (FR-014). */
    fun toRef(): NpcRef = NpcRef(id, name, disambiguator, partyStance, narrativeStatus, portraitImageId)

    /** What lists and the rows of sheet groups show about the NPC, with its portrait (spec 012 FR-005). */
    fun toSummary(): EntitySummary =
        EntitySummary(
            EntityRef(EntityType.NPC, id),
            name,
            disambiguator,
            updatedAt = updatedAt,
            portraitImageId = portraitImageId,
        )

    /** The search document: the texts of the sheet, its locations and organizations and the secret part. */
    fun toSearchDocument(
        locationNames: List<String> = emptyList(),
        organizationNames: List<String> = emptyList(),
    ): SearchDocument =
        SearchDocument(
            EntityRef(EntityType.NPC, id),
            buildList {
                add(SearchField("name", name, secret = false))
                disambiguator?.let { add(SearchField("disambiguator", it, secret = false)) }
                description?.let { add(SearchField("description", it, secret = false, markdown = true)) }
                motivations?.let { add(SearchField("motivations", it, secret = false)) }
                if (roles.isNotEmpty()) add(SearchField("tags", roles.joinToString(", "), secret = false))
                secret?.let { add(SearchField("secret", it, secret = true, markdown = true)) }
                if (locationNames.isNotEmpty()) {
                    add(SearchField("locations", locationNames.joinToString(", "), secret = false))
                }
                if (organizationNames.isNotEmpty()) {
                    add(SearchField("organizations", organizationNames.joinToString(", "), secret = false))
                }
            },
        )
}

/** An NPC as it is listed: its id, name, disambiguator and the two dimensions (FR-008). */
data class NpcRef(
    val id: Uuid,
    val name: String,
    val disambiguator: String?,
    val partyStance: PartyStance? = null,
    val narrativeStatus: NarrativeStatus? = null,
    val portraitImageId: Uuid? = null,
)

/** The party stance of an NPC (FR-007): Desconocido, Aliado, Acompañante, Ex-acompañante, Enemigo. */
enum class PartyStance { UNKNOWN, ALLY, COMPANION, FORMER_COMPANION, ENEMY }

/** The narrative status of an NPC (FR-007): Vivo, Herido, Desaparecido, Muerto. */
enum class NarrativeStatus { ALIVE, WOUNDED, MISSING, DEAD }

/** A list filter on one optional dimension (FR-009): everything, only the unset ones, or one value. */
class DimensionFilter<T : Any> private constructor(
    private val matchesAll: Boolean,
    private val value: T?,
) {
    fun accepts(candidate: T?): Boolean = matchesAll || candidate == value

    companion object {
        /** No filter. */
        fun <T : Any> any(): DimensionFilter<T> = DimensionFilter(true, null)

        /** "Sin indicar": only NPCs without a value. */
        fun <T : Any> unset(): DimensionFilter<T> = DimensionFilter(false, null)

        /** Only NPCs with exactly [value]. */
        fun <T : Any> only(value: T): DimensionFilter<T> = DimensionFilter(false, value)
    }
}

/** Orders NPCs alphabetically ignoring case and accents, then by disambiguator (FR-014). */
val npcOrder: Comparator<NpcRef> =
    compareBy<NpcRef>(
        { NameKey.of(it.name).value },
        { NameKey.of(it.disambiguator.orEmpty()).value },
    ).thenBy { it.id.toString() }

/** The suggestion limit of roles (plan 004 section 2.6). */
const val MAX_SUGGESTIONS = 20
