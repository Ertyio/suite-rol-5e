// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.LinkReading
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.items
import io.github.ertyio.suiterol.core.entitygraph.reference
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.NOTE_MAX
import io.github.ertyio.suiterol.features.links.domain.RELATION_CATEGORY_MAX
import io.github.ertyio.suiterol.features.links.domain.RELATION_LABEL_MAX
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.UNIT_MAX
import kotlin.uuid.Uuid

internal const val LINK_ID = "id"
internal const val DESTINATION = "destino"
internal const val HIGHLIGHTED_BY = "destacada_por"
internal const val ATTITUDES = "actitudes"
internal const val RELATIONS = "relaciones"
internal const val SPECIALIZATION_KEY = "especializacion_de"
internal const val HOLDS_KEY = "tiene"
internal const val LOCATED_IN_KEY = "esta_en"
internal const val QUANTITY_KEY = "cantidad"
internal const val UNIT_KEY = "unidad"

/** The values of an attitude in the portable format (the interface's labels, lowercase). */
internal val ATTITUDE_VALUES =
    mapOf(
        AttitudeValue.TRUSTS to "confía",
        AttitudeValue.NEUTRAL to "neutral",
        AttitudeValue.DISTRUSTS to "desconfía",
        AttitudeValue.HOSTILE to "hostil",
    )

/** The values of the validity of a free relation; "sin indicar" is not written. */
internal val VALIDITY_VALUES =
    mapOf(
        RelationValidity.CURRENT to "vigente",
        RelationValidity.PAST to "pasada",
        RelationValidity.FUTURE to "futura",
    )

/** The types whose files hold the attitudes. */
internal val ATTITUDE_SOURCES = setOf(EntityType.NPC)

/** The kinds of fixed link the contributor writes. */
internal val FIXED_KINDS =
    setOf(
        LinkKind.FREQUENTS,
        LinkKind.MEMBER_OF,
        LinkKind.OPERATES_IN,
        LinkKind.ATTITUDE_TOWARDS,
        LinkKind.ABOUT,
        LinkKind.HAS_CLASS,
        LinkKind.SPECIALIZES,
        LinkKind.HOLDS,
        LinkKind.LOCATED_IN,
    )

/**
 * A header key that holds fixed links of one [kind] from the entities of [sources] to those of [targets]. A key with an
 * [ownTargetMessage] declares no targets to the reader and answers a wrong target with that message (spec 014
 * FR-024); one that is not [highlights] has no `destacada_por`, because no PC is an end of its links.
 */
internal open class FixedKey(
    val name: String,
    val kind: LinkKind,
    val sources: Set<EntityType>,
    val targets: Set<EntityType>,
    val reading: LinkReading,
    val help: String,
) {
    open val ownTargetMessage: String? = null
    open val highlights: Boolean = true

    /** True when an entry may carry `cantidad` and `unidad` (spec 016 FR-021). */
    open val amounts: Boolean = false
}

/** The specializations of a class (spec 014 FR-023): written only in the specialization's file. */
internal object SpecializationKey : FixedKey(
    SPECIALIZATION_KEY,
    LinkKind.SPECIALIZES,
    setOf(EntityType.CHARACTER_CLASS),
    setOf(EntityType.CHARACTER_CLASS),
    LinkReading("es especialización de", "tiene como especialización"),
    "Clases de las que esta clase es especialización; solo se escribe en el fichero de la especialización.",
) {
    override val ownTargetMessage: String = "«$SPECIALIZATION_KEY» debe apuntar a una clase"
    override val highlights: Boolean = false
}

/** What a PC or an NPC has (spec 016 FR-021): written only in the holder's file; no `destacada_por`. */
internal object HoldsKey : FixedKey(
    HOLDS_KEY,
    LinkKind.HOLDS,
    setOf(EntityType.NPC, EntityType.PC),
    setOf(EntityType.ITEM),
    LinkReading("tiene", "en manos de"),
    "Objetos que el PJ o el PNJ tiene, con cantidad y unidad opcionales.",
) {
    override val ownTargetMessage: String = "«$HOLDS_KEY» debe apuntar a un objeto"
    override val highlights: Boolean = false
    override val amounts: Boolean = true
}

/** Where an object is (spec 016 FR-021): written only in the object's file; no `destacada_por`. */
internal object LocatedInKey : FixedKey(
    LOCATED_IN_KEY,
    LinkKind.LOCATED_IN,
    setOf(EntityType.ITEM),
    setOf(EntityType.LOCATION),
    LinkReading("está en", "alberga"),
    "Ubicaciones donde está el objeto, con cantidad y unidad opcionales.",
) {
    override val ownTargetMessage: String = "«$LOCATED_IN_KEY» debe apuntar a una ubicación"
    override val highlights: Boolean = false
    override val amounts: Boolean = true
}

internal val FIXED_KEYS =
    listOf(
        FixedKey(
            "conoce",
            LinkKind.FREQUENTS,
            setOf(EntityType.PC),
            setOf(EntityType.LOCATION),
            LinkReading("conoce", "la conocen"),
            "Ubicaciones que el PJ conoce.",
        ),
        FixedKey(
            "frecuenta",
            LinkKind.FREQUENTS,
            setOf(EntityType.NPC),
            setOf(EntityType.LOCATION),
            LinkReading("frecuenta", "la frecuentan"),
            "Ubicaciones que el PNJ frecuenta.",
        ),
        FixedKey(
            "miembro_de",
            LinkKind.MEMBER_OF,
            setOf(EntityType.NPC, EntityType.PC),
            setOf(EntityType.ORGANIZATION),
            LinkReading("miembro de", "miembros"),
            "Organizaciones de las que es miembro.",
        ),
        FixedKey(
            "opera_en",
            LinkKind.OPERATES_IN,
            setOf(EntityType.ORGANIZATION),
            setOf(EntityType.LOCATION),
            LinkReading("opera en", "operan aquí"),
            "Ubicaciones donde opera la organización.",
        ),
        FixedKey(
            "sobre",
            LinkKind.ABOUT,
            setOf(EntityType.INFORMATION),
            LinkKind.ABOUT.targetTypes,
            LinkReading("sobre", "información"),
            "Entidades sobre las que trata la información.",
        ),
        FixedKey(
            "clases",
            LinkKind.HAS_CLASS,
            setOf(EntityType.NPC, EntityType.PC),
            setOf(EntityType.CHARACTER_CLASS),
            LinkReading("clase", "la tienen"),
            "Clases u oficios del personaje.",
        ),
        SpecializationKey,
        HoldsKey,
        LocatedInKey,
    )

/** One target of a link as written in a header, with the PCs that highlighted it. */
internal class Item(
    val target: EntityRef,
    val holders: List<EntityRef>,
    val line: Int?,
    val fields: Map<String, PortableValue>,
    val id: Uuid? = null,
)

/** The text of `id` in [fields] when it is not a valid UUID, else null. */
internal fun malformedIdOf(fields: Map<String, PortableValue>): String? =
    fields.text(LINK_ID)?.takeIf { idOf(fields) == null }

/** The link id written in [fields]; null when missing or not a UUID. */
internal fun idOf(fields: Map<String, PortableValue>): Uuid? =
    fields.text(LINK_ID)?.let { runCatching { Uuid.parse(it.trim()) }.getOrNull() }

/** The items of a reference list: each a reference alone or an entry with `destino` (or `pj`). */
internal fun itemsOf(values: List<PortableValue>): List<Item> =
    values.mapNotNull { value ->
        when (value) {
            is PortableValue.Reference -> Item(value.ref, emptyList(), value.line, emptyMap())
            is PortableValue.Entry -> destinationOf(value)
            else -> null
        }
    }

/** The target of [entry] (`destino`, or `pj` in an attitude) with its highlights; null when it has none. */
internal fun destinationOf(entry: PortableValue.Entry): Item? =
    (entry.fields.reference(DESTINATION) ?: entry.fields.reference("pj"))?.let {
        Item(it, holdersOf(entry.fields), entry.line, entry.fields, idOf(entry.fields))
    }

/** The PCs listed in `destacada_por` of [fields]. */
internal fun holdersOf(fields: Map<String, PortableValue>): List<EntityRef> =
    fields.items(HIGHLIGHTED_BY).mapNotNull { (it as? PortableValue.Reference)?.ref }

/** The text on one line: runs of line breaks, with the spaces around them, become one space. */
internal fun oneLineOf(text: String): String = text.trim().replace(Regex("\\s*[\\r\\n]+\\s*"), " ")

/** The keys this contributor declares, in file order (plan 013 section 3). */
internal object LinksKeys {
    private val ORDER =
        listOf(
            "conoce",
            "frecuenta",
            "miembro_de",
            "opera_en",
            "sobre",
            "clases",
            SPECIALIZATION_KEY,
            HOLDS_KEY,
            LOCATED_IN_KEY,
            ATTITUDES,
            RELATIONS,
        )

    /** The keys of the files of [type]. */
    fun of(type: EntityType): List<PortableKey> =
        buildList {
            FIXED_KEYS.filter { type in it.sources }.forEach { add(referenceKey(it)) }
            if (type in ATTITUDE_SOURCES) add(attitudesKey())
            add(relationsKey())
        }.sortedBy { ORDER.indexOf(it.name) }

    private fun referenceKey(definition: FixedKey): PortableKey {
        val declared = if (definition.ownTargetMessage == null) definition.targets else emptySet()
        val fields =
            when {
                definition.amounts -> "«$LINK_ID», «$DESTINATION», «$QUANTITY_KEY» y «$UNIT_KEY»"
                definition.highlights -> "«$LINK_ID», «$DESTINATION» y «$HIGHLIGHTED_BY»"
                else -> "«$LINK_ID» y «$DESTINATION»"
            }
        return PortableKey(
            definition.name,
            PortableKind.REFERENCE_LIST,
            targets = declared,
            entry =
                listOfNotNull(idKey(), destinationKey(declared)) +
                    (if (definition.amounts) amountKeys() else emptyList()) +
                    listOfNotNull(holdersKey().takeIf { definition.highlights }),
            reading = definition.reading,
            help = definition.help + " Una ruta o una entrada con $fields.",
        )
    }

    private fun attitudesKey(): PortableKey =
        PortableKey(
            ATTITUDES,
            PortableKind.ENTRY_LIST,
            entry =
                listOf(
                    idKey(),
                    PortableKey(
                        "pj",
                        PortableKind.REFERENCE,
                        required = true,
                        targets = setOf(EntityType.PC),
                        help = "PJ.",
                    ),
                    PortableKey(
                        "actitud",
                        PortableKind.CHOICE,
                        required = true,
                        choices = ATTITUDE_VALUES.values.toList(),
                        help = "Actitud del PNJ hacia el PJ.",
                    ),
                    PortableKey(
                        "nota",
                        PortableKind.TEXT,
                        help = "Nota sobre la actitud (hasta $NOTE_MAX caracteres).",
                    ),
                    holdersKey(),
                ),
            reading = LinkReading("actitud hacia", "actitud de"),
            help = "Actitudes del PNJ hacia los PJs; sin entrada es «sin indicar».",
        )

    private fun relationsKey(): PortableKey =
        PortableKey(
            RELATIONS,
            PortableKind.ENTRY_LIST,
            entry =
                listOf(
                    idKey(),
                    destinationKey(EntityType.entries.toSet()),
                    PortableKey(
                        "etiqueta",
                        PortableKind.TEXT,
                        required = true,
                        help = "Etiqueta de la relación (hasta $RELATION_LABEL_MAX caracteres).",
                    ),
                    PortableKey("etiqueta_inversa", PortableKind.TEXT, help = "Etiqueta leída desde el destino."),
                    PortableKey(
                        "categorias",
                        PortableKind.TEXT_LIST,
                        help = "Categorías (hasta $RELATION_CATEGORY_MAX caracteres cada una).",
                    ),
                    PortableKey(
                        "vigencia",
                        PortableKind.CHOICE,
                        choices = VALIDITY_VALUES.values.toList(),
                        help = "Cuándo vale la relación; sin valor es «sin indicar».",
                    ),
                    PortableKey("borrador", PortableKind.FLAG, help = "Si la relación todavía no es canon."),
                    PortableKey("destacada", PortableKind.FLAG, help = "Si el DM la destaca."),
                    PortableKey("descripcion", PortableKind.LONG_TEXT, help = "Descripción de la relación."),
                    holdersKey(),
                    PortableKey(
                        "creado",
                        PortableKind.MOMENT,
                        help = "Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar.",
                    ),
                    PortableKey(
                        "modificado",
                        PortableKind.MOMENT,
                        help = "Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación.",
                    ),
                ),
            help = "Relaciones libres con otras entidades, escritas en el fichero de su origen.",
        )

    private fun idKey() =
        PortableKey(
            LINK_ID,
            PortableKind.TEXT,
            help = "Id del vínculo (UUID); si falta, la importación crea uno.",
        )

    private fun destinationKey(targets: Set<EntityType>) =
        PortableKey(
            DESTINATION,
            PortableKind.REFERENCE,
            required = true,
            targets = targets,
            help = "Fichero de destino.",
        )

    private fun amountKeys() =
        listOf(
            PortableKey(
                QUANTITY_KEY,
                PortableKind.TEXT,
                help = "Cantidad positiva, con punto decimal, hasta 12 cifras y 6 decimales; se conserva tal cual.",
            ),
            PortableKey(UNIT_KEY, PortableKind.TEXT, help = "Unidad libre, de 1 a $UNIT_MAX caracteres."),
        )

    private fun holdersKey() =
        PortableKey(
            HIGHLIGHTED_BY,
            PortableKind.REFERENCE_LIST,
            targets = setOf(EntityType.PC),
            help = "PJs que destacan este vínculo; deben ser uno de sus extremos.",
        )
}
