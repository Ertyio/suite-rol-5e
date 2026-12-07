// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.domain

import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** When a free relation holds (spec 009 FR-004). [UNSPECIFIED] is "Sin indicar", the default. */
enum class RelationValidity { CURRENT, PAST, FUTURE, UNSPECIFIED }

/**
 * A free relation between two entities (spec 009): [label] read from [source] to [target], and [inverseLabel] read
 * the other way (null when there is none). It is a row of `link` of kind `FREE_RELATION`; [updatedAt] is the time of
 * its last create or edit (FR-005). [categories] keep the spelling stored in the campaign.
 */
@Suppress("LongParameterList")
data class FreeRelation(
    val id: Uuid,
    val source: EntityRef,
    val target: EntityRef,
    val label: String,
    val inverseLabel: String?,
    val categories: List<String>,
    val validity: RelationValidity,
    val draft: Boolean,
    val description: String?,
    val highlighted: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    /** The comparison key of the label (ignoring case and accents). */
    val labelKey: String get() = relationKey(label)

    /**
     * The label as read from the entity [entityId], for search (FR-018): the label from the source; from the target
     * the inverse label, or the label when there is none. Null when the entity is neither end.
     */
    fun labelFrom(entityId: Uuid): String? =
        when (entityId) {
            source.id -> label
            target.id -> inverseLabel ?: label
            else -> null
        }
}

/** The key of a label or a category: its text without case and accents (spec 009 FR-002, FR-004). */
fun relationKey(text: String): String = NameKey.of(text).value

/** The longest label or inverse label (FR-003). */
const val RELATION_LABEL_MAX = 80

/** The longest category (FR-004). */
const val RELATION_CATEGORY_MAX = 40

/** The longest description of a relation (assumption: the limit of the other long texts). */
const val RELATION_DESCRIPTION_MAX = TextRules.LONG_TEXT_MAX

private val LINE_BREAKS = Regex("\\s*[\\r\\n]+\\s*")

/** A text made one line: each run of line breaks, with the spaces around it, becomes one space; then trimmed. */
internal fun oneLine(text: String): String = text.trim().replace(LINE_BREAKS, " ")

/** The label of a relation (FR-003): one line, trimmed, 1-80 characters. */
object RelationLabel {
    /** The normalized label; throws `InvalidFields` on [field] when it is empty or too long. */
    fun of(
        text: String,
        field: String = "label",
    ): String = TextRules.validate { required(field, oneLine(text), RELATION_LABEL_MAX) }

    /** The normalized inverse label, or null when it is blank (FR-003); throws `InvalidFields` when too long. */
    fun inverse(text: String?): String? =
        TextRules.validate { optional("inverseLabel", text?.let(::oneLine), RELATION_LABEL_MAX) }
}

/** A category of a relation (FR-004): one line, trimmed, 1-40 characters. */
object RelationCategory {
    /** The normalized category; throws `InvalidFields` on `categories` when it is empty or too long. */
    fun of(text: String): String = TextRules.validate { required("categories", oneLine(text), RELATION_CATEGORY_MAX) }
}

/**
 * The twelve categories the field suggests first, in this order (FR-016). Their spelling is the one a typed equal
 * category takes when the campaign has none yet.
 */
val SUGGESTED_CATEGORIES: List<String> =
    listOf(
        "parentesco",
        "amistad",
        "íntima",
        "profesional",
        "comercial",
        "política",
        "militar",
        "jerárquica",
        "ideológica o religiosa",
        "deuda u obligación",
        "enemistad",
        "rivalidad",
    )

/** The filters of the list (FR-008); a null filter does not filter. [categoryKey] is a [relationKey]. */
data class FreeRelationFilter(
    val entityId: Uuid? = null,
    val otherEntityId: Uuid? = null,
    val categoryKey: String? = null,
    val validity: RelationValidity? = null,
)

/** A label or inverse label used in the campaign, [uses] times in all, and the inverse it is most used with. */
data class LabelSuggestion(
    val text: String,
    val pairedWith: String?,
    val uses: Int,
)

/** How many relations have exactly this [label] and [inverseLabel]; what the repository gives suggestions. */
data class LabelUse(
    val label: String,
    val inverseLabel: String?,
    val uses: Int,
)

/** Order of the list (FR-010): highlighted first, then current and unspecified, future, past; newest change first. */
val freeRelationOrder: Comparator<FreeRelation> =
    compareBy<FreeRelation> { if (it.highlighted) 0 else 1 }
        .thenBy {
            when (it.validity) {
                RelationValidity.CURRENT, RelationValidity.UNSPECIFIED -> 0
                RelationValidity.FUTURE -> 1
                RelationValidity.PAST -> 2
            }
        }.thenByDescending { it.updatedAt }
        .thenByDescending { it.id.toString() }
