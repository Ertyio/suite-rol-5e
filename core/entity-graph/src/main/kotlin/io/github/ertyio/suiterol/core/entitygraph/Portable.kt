// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * The kinds of value a header key of the portable format can hold (spec 013, ADR-0009 section 4). The way each is
 * written in YAML belongs to the portability engine; contributors only produce and read [PortableValue]s.
 */
enum class PortableKind {
    /** A text of one line. */
    TEXT,

    /** A text that may span several lines. */
    LONG_TEXT,

    /** A flag; a `false` is not written. */
    FLAG,

    /** A moment, ISO 8601 in UTC. */
    MOMENT,

    /** One of [PortableKey.choices]. */
    CHOICE,

    /** An entity of the package. */
    REFERENCE,

    /** An image of the package. */
    IMAGE,

    /** A list of texts. */
    TEXT_LIST,

    /**
     * A list of references. When [PortableKey.entry] is not empty an item may also be an entry; its first field is the
     * reference, and an item without the other fields may be written as that reference alone.
     */
    REFERENCE_LIST,

    /** A list of entries, each described by [PortableKey.entry]. */
    ENTRY_LIST,
}

/**
 * How a key reads in the generated `Vínculos` section: [fromSource] on the file of the entity that holds the key and
 * [fromTarget] on the file of the entity it points to (for example `frecuenta` and `la frecuentan`).
 */
data class LinkReading(
    val fromSource: String,
    val fromTarget: String,
)

/**
 * The declaration of one header key, made once by its owner. Portability checks the shape of every header, resolves
 * references and generates the format documents from these declarations.
 *
 * [name] is Spanish, ASCII, snake case. [choices] are the allowed values of a [PortableKind.CHOICE]. [targets] are the
 * entity types a reference may point to. [entry] describes the fields of each entry of a list. [reading] says how the
 * key reads in the `Vínculos` section, or null when it does not appear there. [help] is Spanish and goes to
 * `FORMATO.md` and the schema.
 */
data class PortableKey(
    val name: String,
    val kind: PortableKind,
    val required: Boolean = false,
    val choices: List<String> = emptyList(),
    val targets: Set<EntityType> = emptySet(),
    val entry: List<PortableKey> = emptyList(),
    val reading: LinkReading? = null,
    val help: String,
)

/**
 * A body section a contributor owns. [heading] is written as `## <heading>`; an empty one is the text without heading
 * (the information item's). [field] is the text whose mentions the
 * section holds, or null for none. [copies] marks the section of common knowledge copies (`Lo que sabe`). [order]
 * is the position of the section in the sheet across all contributors (lower first; equal values keep the order of
 * the contributors), because the sections of several owners interleave.
 */
data class PortableSection(
    val heading: String,
    val field: MentionField?,
    val help: String,
    val copies: Boolean = false,
    val order: Int = 0,
)

/** A value read from a package or written to it. [line] is its line in the file when read, otherwise null. */
sealed interface PortableValue {
    /** The 1-based line of the value in its file, when it was read. */
    val line: Int?

    /** A text (also a [PortableKind.LONG_TEXT], a [PortableKind.CHOICE] and a [PortableKind.TEXT] item). */
    data class Text(
        val value: String,
        override val line: Int? = null,
    ) : PortableValue

    /** A flag. */
    data class Flag(
        val value: Boolean,
        override val line: Int? = null,
    ) : PortableValue

    /** A moment. */
    data class Moment(
        val value: Instant,
        override val line: Int? = null,
    ) : PortableValue

    /** A reference to an entity of the package. */
    data class Reference(
        val ref: EntityRef,
        override val line: Int? = null,
    ) : PortableValue

    /** A reference to an image of the package. */
    data class Image(
        val id: Uuid,
        override val line: Int? = null,
    ) : PortableValue

    /** The items of a list, in order. */
    data class Items(
        val values: List<PortableValue>,
        override val line: Int? = null,
    ) : PortableValue

    /** An entry of a list: its fields by key name, in order. */
    data class Entry(
        val fields: Map<String, PortableValue>,
        override val line: Int? = null,
    ) : PortableValue
}

/**
 * A long text of an entity. [heading] is the section heading, or null for the text of an information item. [markdown]
 * is the stored form (mention tokens). [copies] holds the subsections of the section of common knowledge copies.
 */
data class PortableText(
    val heading: String?,
    val markdown: String,
    val copies: List<PortableCopy> = emptyList(),
)

/**
 * A copy of common knowledge in the section `Lo que sabe`. [source] is null when the source does not exist (spec 013
 * FR-010); [sourceId] is its id (when read from a package and the source is unknown, the nil UUID); [sourceName] is
 * its name when the copy was made; [markdown] is the copied text.
 */
data class PortableCopy(
    val source: EntityRef?,
    val sourceId: Uuid,
    val sourceName: String,
    val markdown: String,
)

/**
 * What one contributor knows of one entity: only the keys it owns, in its order ([header]), and its [texts]. Parts of
 * the same [ref] from several contributors are merged by portability.
 */
data class PortablePart(
    val ref: EntityRef,
    val header: Map<String, PortableValue>,
    val texts: List<PortableText> = emptyList(),
)

/**
 * A problem found while checking the parts read from a package. [message] is Spanish and carries neither the file nor
 * the line, which portability adds. A [warning] does not stop the import.
 */
data class PortableProblem(
    val ref: EntityRef,
    val key: String?,
    val line: Int?,
    val message: String,
    val warning: Boolean = false,
)

/**
 * What a feature contributes to the export and import of a campaign (spec 013): the header keys and the body
 * sections it owns in the files of each type, its part of every entity, the checks only it can make and the writes of
 * its parts. It writes through its repositories, never through its use cases (no mention sync, no search indexing:
 * portability does both at the end).
 */
interface PortableContributor {
    /** The header keys this contributor owns in the files of [type], in file order. */
    fun keys(type: EntityType): List<PortableKey>

    /** The body sections this contributor owns in the files of [type]. */
    fun sections(type: EntityType): List<PortableSection>

    /**
     * Its part of every entity of the open campaign that has something of it, in a stable order. Values are already in
     * the format's terms (Spanish values; references as [PortableValue.Reference]).
     */
    fun export(): List<PortablePart>

    /**
     * The problems of [parts] that only the owner can see (name rules, repeated names, cycles, repeated links...).
     * [packageRefs] are the entities of the package. It never writes; the shape, the required keys, the choices and the
     * references are already checked.
     */
    fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem>

    /**
     * Writes [parts] into the open, new campaign, inside the import transaction, keeping ids and times; [now] stands
     * in for a missing time.
     */
    fun import(
        parts: List<PortablePart>,
        now: Instant,
    )

    /** The name lists and mentions show for the entity of [part]; null when this contributor does not own it. */
    fun nameOf(part: PortablePart): String?
}

/** The text of [key], or null. */
fun Map<String, PortableValue>.text(key: String): String? = (this[key] as? PortableValue.Text)?.value

/** The flag [key], or null when it is absent. */
fun Map<String, PortableValue>.flag(key: String): Boolean? = (this[key] as? PortableValue.Flag)?.value

/** The moment [key], or null. */
fun Map<String, PortableValue>.moment(key: String): Instant? = (this[key] as? PortableValue.Moment)?.value

/** The reference [key], or null. */
fun Map<String, PortableValue>.reference(key: String): EntityRef? = (this[key] as? PortableValue.Reference)?.ref

/** The image id [key], or null. */
fun Map<String, PortableValue>.image(key: String): Uuid? = (this[key] as? PortableValue.Image)?.id

/** The items of the list [key]; empty when absent. */
fun Map<String, PortableValue>.items(key: String): List<PortableValue> =
    (this[key] as? PortableValue.Items)?.values.orEmpty()

/** The texts of the list [key]; empty when absent. */
fun Map<String, PortableValue>.textList(key: String): List<String> =
    items(key).mapNotNull { (it as? PortableValue.Text)?.value }

/** The entries of the list [key]; empty when absent. */
fun Map<String, PortableValue>.entries(key: String): List<PortableValue.Entry> =
    items(key).filterIsInstance<PortableValue.Entry>()

/** The markdown of the text of this part with [heading] (null: the text without heading), or null when it has none. */
fun PortablePart.body(heading: String?): String? = texts.firstOrNull { it.heading == heading }?.markdown

/** Builds the header of a [PortablePart] leaving out what the format does not write (empty values, `false`). */
class PortableHeaderBuilder {
    private val values = LinkedHashMap<String, PortableValue>()

    /** A text; null or empty is not written. */
    fun text(
        key: String,
        value: String?,
    ) {
        if (!value.isNullOrEmpty()) values[key] = PortableValue.Text(value)
    }

    /** A flag; a `false` is not written unless [always]. */
    fun flag(
        key: String,
        value: Boolean,
        always: Boolean = false,
    ) {
        if (value || always) values[key] = PortableValue.Flag(value)
    }

    /** A moment; null is not written. */
    fun moment(
        key: String,
        value: Instant?,
    ) {
        if (value != null) values[key] = PortableValue.Moment(value)
    }

    /** A reference; null is not written. */
    fun reference(
        key: String,
        ref: EntityRef?,
    ) {
        if (ref != null) values[key] = PortableValue.Reference(ref)
    }

    /** An image; null is not written. */
    fun image(
        key: String,
        id: Uuid?,
    ) {
        if (id != null) values[key] = PortableValue.Image(id)
    }

    /** A list of texts; an empty list is not written. */
    fun textList(
        key: String,
        texts: List<String>,
    ) = items(key, texts.map { PortableValue.Text(it) })

    /** A list of values; an empty list is not written. */
    fun items(
        key: String,
        list: List<PortableValue>,
    ) {
        if (list.isNotEmpty()) values[key] = PortableValue.Items(list)
    }

    /** The header built. */
    fun build(): Map<String, PortableValue> = values
}

/** The header of a part built with [block]. */
fun portableHeader(block: PortableHeaderBuilder.() -> Unit): Map<String, PortableValue> =
    PortableHeaderBuilder().apply(block).build()
