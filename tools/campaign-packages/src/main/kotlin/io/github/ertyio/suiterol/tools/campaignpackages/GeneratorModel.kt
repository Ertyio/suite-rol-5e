// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

/** A typed link entry of a header: `destino` (or `pj` for an attitude), its [fields] and the PCs that highlight it. */
internal class GenLink(
    val id: String,
    val target: GenEntity,
    val targetKey: String = "destino",
    val fields: List<Pair<String, String>> = emptyList(),
    val highlightedBy: List<GenEntity> = emptyList(),
)

/** The words of a free relation: its label, the label read from the other end, categories and description. */
internal class RelationText(
    val label: String,
    val inverse: String?,
    val categories: List<String>,
    val description: String?,
)

/** The flags of a free relation: when it holds, whether it is a draft and whether the DM highlights it. */
internal class RelationState(
    val validity: String?,
    val draft: Boolean,
    val highlighted: Boolean,
)

/** When an entity or a relation was created and last modified, as ISO 8601 texts. */
internal class Stamp(
    val created: String,
    val modified: String,
)

/** A free relation (`relaciones`). */
internal class GenRelation(
    val id: String,
    val target: GenEntity,
    val text: RelationText,
    val state: RelationState,
    val highlightedBy: List<GenEntity>,
    val stamp: Stamp,
)

/** A copy of common knowledge in the file of a PC: [text] is what the PC holds, [copiedAt] when it was copied. */
internal class GenCopy(
    val source: GenEntity,
    val copiedAt: String,
    val text: String,
)

/** One entity of a generated package, built in phases: names, ids, links, texts, then rendered. */
internal class GenEntity(
    val folder: PackageFolder,
    val index: Int,
    val id: String,
    val name: String,
    val distinctive: String?,
    val stamp: Stamp,
) {
    /** The path of the file, like the export names it (`<name>.md`, or `<name> (<distintivo>).md` for a twin). */
    val path: String = folder.folder + "/" + FileName.of(name, distinctive) + ".md"

    /** Typed links by header key, in the order the keys are written. */
    val links = LinkedHashMap<String, MutableList<GenLink>>()
    val relations = mutableListOf<GenRelation>()
    val copies = mutableListOf<GenCopy>()
    var parent: GenEntity? = null
    var draft = false
    var rumor = false
    var roles: List<String> = emptyList()
    var kinds: List<String> = emptyList()
    var extras: List<Pair<String, String>> = emptyList()

    /** The common knowledge of this entity, when it has some; the date it was written is [knowledgeModified]. */
    var knowledge: String? = null
    var knowledgeModified: String? = null

    /** The sections of the body (heading to text); the text of an information item has an empty heading. */
    val sections = mutableListOf<Pair<String, String>>()
}

/** File names as the export writes them (spec 013 FR-004), for the names this generator can produce. */
internal object FileName {
    fun of(
        name: String,
        distinctive: String?,
    ): String = if (distinctive == null) name else "$name ($distinctive)"
}
