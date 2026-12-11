// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * How the entities of one type are placed in a portable package (spec 015 FR-008, spec 013 FR-002): the folder, the
 * `tipo` of the header, the label of the index, the sample entities of the format documents and the naming rule of the
 * files.
 */
data class PackageEntry(
    /** The type whose entities this entry places. */
    val type: EntityType,
    /** The place of the type in the index of `Campaña.md` and in the schema; lower first. */
    val position: Int,
    /** The folder that holds the files of the type (`pnjs`). */
    val folder: String,
    /** The value of the `tipo` key of those files (`pnj`). */
    val tipo: String,
    /** The heading of the type in the index (`PNJs`). */
    val label: String,
    /** What one file is, in the description of the layout in `FORMATO.md` (`personaje no jugador`). */
    val noun: String,
    /**
     * The header key that names the file of an entity that has no `nombre` (information: `titulo`); when it is blank
     * too, the first words of the text. Null when the entity is named after its name.
     */
    val titleKey: String? = null,
    /** The sample entities of the type; exactly one is the example of `FORMATO.md`. */
    val samples: List<PackageSample>,
) {
    init {
        require(samples.count { it.example } == 1) { "$folder needs exactly one example sample" }
    }
}

/**
 * One entity of the fixed sample campaign that gives the examples of `FORMATO.md`. The [number] makes its id (see
 * [sampleId]); [build] gives its part, finding the other samples by name through the [PackageSampleContext], so that
 * no feature names the type of another.
 */
class PackageSample(
    /** The name of the entity, which other samples use to refer to it. */
    val name: String,
    /** The number of the sample, 1 to 11; the ids of the links of the sample are 20 to 31 and the portrait is 9. */
    val number: Int,
    /** Whether the file of this entity is the example of its type in `FORMATO.md`. */
    val example: Boolean = false,
    /** Builds the part of the entity. */
    val build: (PackageSampleContext) -> PortablePart,
)

/** What a [PackageSample] may use to build its part. */
interface PackageSampleContext {
    /** When the sample entities were created, last modified and (the copy of knowledge) copied. */
    val created: Instant
    val modified: Instant
    val copied: Instant

    /** The reference of the sample entity named [name]; throws for an unknown name. */
    fun ref(name: String): EntityRef

    /** The mention of the sample entity named [name], as stored: `@[Name](entity:<uuid>)`. */
    fun mention(name: String): String
}

/** The fixed id of the sample number [n] (and of the links and the image of the sample, 20 and up and 9). */
fun sampleId(n: Int): Uuid = Uuid.parse("0197a000-0000-7000-8000-%012d".format(n))

/** The `creado` and `modificado` keys of a sample entity, which close its header. */
fun PackageSampleContext.timestamps(): Map<String, PortableValue> =
    portableHeader {
        moment("creado", created)
        moment("modificado", modified)
    }

/** A link entry of a sample: its id (the numbers 20 and up are links), its destination and the other fields. */
fun sampleLink(
    n: Int,
    destination: EntityRef,
    vararg others: Pair<String, PortableValue>,
): PortableValue.Entry =
    PortableValue.Entry(
        mapOf(
            "id" to PortableValue.Text(sampleId(n).toString()),
            "destino" to PortableValue.Reference(destination),
        ) + others.toMap(),
    )
