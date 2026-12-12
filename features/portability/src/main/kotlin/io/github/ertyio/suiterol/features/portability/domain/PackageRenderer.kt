// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("ReturnCount", "TooManyFunctions")

package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableSection
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.text
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** An image of the campaign as the package lists it (`imagenes` of `Campaña.md`). */
data class PackageImage(
    val id: Uuid,
    val name: String,
    val extension: String,
    val uploadedAt: Instant,
)

// The quantity of a "Tiene" or an "Está en" is a text, written raw when it has the shape of a decimal number.
private const val QUANTITY_KEY = "cantidad"
private val QUANTITY_TEXT = Regex("[0-9]+(\\.[0-9]+)?")

/** Everything the export of a campaign needs, read from the open campaign. */
class ExportModel(
    val campaignName: String,
    val description: String?,
    val parts: List<PortablePart>,
    val names: Map<EntityRef, String>,
    val images: List<PackageImage>,
)

/** A file of the package: [text] for a text file, or the image [imageId] whose bytes the caller adds. */
class RenderedFile(
    val path: String,
    val text: String? = null,
    val imageId: Uuid? = null,
    val entity: EntityRef? = null,
)

/**
 * Writes a campaign as the files of the package (spec 013 FR-002-FR-011): pure but for the YAML [frontMatter] port.
 * Same input, same files, in a fixed order (FR-011).
 */
class PackageRenderer(
    private val declarations: FormatDeclarations,
    private val frontMatter: FrontMatter,
) {
    /** `Campaña.md`, then the files of the entities folder by folder (by path), then the images (by path). */
    fun render(model: ExportModel): List<RenderedFile> {
        val context = Context(model)
        val ordered =
            model.parts.sortedWith(
                compareBy({ declarations.entry(it.ref.type).position }, { context.paths.getValue(it.ref) }),
            )
        val entityFiles = ordered.map { context.entityFile(it) }
        val images = model.images.sortedBy { context.imagePaths.getValue(it.id) }
        return listOf(context.campaignFile()) + entityFiles +
            images.map { RenderedFile(context.imagePaths.getValue(it.id), imageId = it.id) }
    }

    private inner class Context(
        val model: ExportModel,
    ) {
        val byId: Map<Uuid, EntityRef> = model.parts.associate { it.ref.id to it.ref }
        val partOf: Map<EntityRef, PortablePart> = model.parts.associateBy { it.ref }
        val paths: Map<EntityRef, String> = entityPaths()
        val imagePaths: Map<Uuid, String> = imagePaths()
        private val mentions: Map<EntityRef, Set<EntityRef>> = mentionsOf()
        private val linkLines: Map<EntityRef, List<LinkLine>> =
            LinksSection.linesOf(model.parts, declarations::keys, mentions)

        fun nameOf(ref: EntityRef): String = model.names[ref] ?: FileNames.UNNAMED

        /** The text of a link to [ref]: its name and its disambiguator in parentheses, as the app shows it (FR-003). */
        fun labelOf(ref: EntityRef): String {
            val disambiguator =
                partOf[ref]
                    ?.header
                    ?.text(PackageLayout.DISAMBIGUATOR_KEY)
                    ?.trim()
                    ?.ifEmpty { null }
            return if (disambiguator == null) nameOf(ref) else "${nameOf(ref)} ($disambiguator)"
        }

        private fun entityPaths(): Map<EntityRef, String> {
            val result = HashMap<EntityRef, String>()
            for (folder in declarations.entries) {
                val parts = model.parts.filter { it.ref.type == folder.type }
                val candidates =
                    parts.map {
                        NameCandidate(it.ref.id, baseName(it), it.header.text(PackageLayout.DISAMBIGUATOR_KEY))
                    }
                val files = FileNames.assign(candidates, PackageLayout.ENTITY_EXTENSION)
                for (part in parts) result[part.ref] = "${folder.folder}/${files.getValue(part.ref.id)}"
            }
            return result
        }

        private fun baseName(part: PortablePart): String {
            val titleKey = declarations.entry(part.ref.type).titleKey ?: return nameOf(part.ref)
            val title =
                part.header
                    .text(titleKey)
                    ?.trim()
                    ?.ifEmpty { null }
            return title ?: FileNames.firstWords(
                plain(
                    part.texts
                        .firstOrNull()
                        ?.markdown
                        .orEmpty(),
                ),
            )
        }

        private fun plain(markdown: String): String =
            StoredMentions.parse(markdown).reversed().fold(markdown) { text, token ->
                text.replaceRange(
                    token.start,
                    token.end,
                    if (token.ownText) token.name else byId[token.id]?.let(::nameOf) ?: token.name,
                )
            }

        private fun imagePaths(): Map<Uuid, String> {
            val candidates = model.images.map { NameCandidate(it.id, it.name) }
            val byExtension = model.images.associate { it.id to it.extension }
            val files = FileNames.assign(candidates, "")
            return model.images.associate { image ->
                val stem = files.getValue(image.id)
                image.id to "${PackageLayout.IMAGES_FOLDER}/$stem.${byExtension.getValue(image.id)}"
            }
        }

        private fun mentionsOf(): Map<EntityRef, Set<EntityRef>> =
            model.parts.associate { part ->
                val sections =
                    declarations
                        .sections(
                            part.ref.type,
                        ).filter { it.field != null }
                        .map { it.heading.ifEmpty { null } }
                val texts = part.texts.filter { it.heading in sections }
                part.ref to
                    texts
                        .flatMap { StoredMentions.parse(it.markdown) }
                        .mapNotNull { byId[it.id] }
                        .filter { it != part.ref }
                        .toSet()
            }

        fun lookup(id: Uuid): MentionTarget? = byId[id]?.let { ref -> MentionTarget(nameOf(ref), paths.getValue(ref)) }

        fun entityFile(part: PortablePart): RenderedFile {
            val path = paths.getValue(part.ref)
            val header = headerOf(part, path)
            val body = bodyOf(part, path)
            return RenderedFile(path, frontMatter.write(header) + "\n" + body, entity = part.ref)
        }

        private fun headerOf(
            part: PortablePart,
            path: String,
        ): OutMap {
            val keys = declarations.keys(part.ref.type)
            val entries = mutableListOf<Pair<String, YamlOut>>()
            entries += "id" to OutString(part.ref.id.toString())
            entries += "tipo" to OutString(declarations.entry(part.ref.type).tipo)
            for (key in keys) {
                val value = part.header[key.name] ?: continue
                convert(value, key, path)?.let { entries += key.name to it }
            }
            return OutMap(entries)
        }

        private fun convert(
            value: PortableValue,
            key: PortableKey?,
            from: String,
        ): YamlOut? =
            when (value) {
                is PortableValue.Text -> {
                    // A quantity is written as it is, never quoted, with every digit (spec 016 FR-023).
                    if (key?.name == QUANTITY_KEY && QUANTITY_TEXT.matches(value.value)) {
                        OutRaw(value.value)
                    } else {
                        OutString(value.value)
                    }
                }

                is PortableValue.Flag -> {
                    OutRaw(value.value.toString())
                }

                is PortableValue.Moment -> {
                    OutRaw(value.value.toString())
                }

                is PortableValue.Reference -> {
                    paths[value.ref]?.let { OutString(it) }
                }

                is PortableValue.Image -> {
                    imagePaths[value.id]?.let { OutString(it) }
                }

                is PortableValue.Items -> {
                    value.values
                        .mapNotNull {
                            convert(
                                it,
                                key,
                                from,
                            )
                        }.takeIf { it.isNotEmpty() }
                        ?.let(::OutList)
                }

                is PortableValue.Entry -> {
                    entry(value, key, from)
                }
            }

        private fun entry(
            value: PortableValue.Entry,
            key: PortableKey?,
            from: String,
        ): YamlOut? {
            val declared = key?.entry.orEmpty()
            val converted = mutableListOf<Pair<String, YamlOut>>()
            val fields = declared.mapNotNull { f -> value.fields[f.name]?.let { f.name to (f to it) } }
            val extra = value.fields.filterKeys { name -> declared.none { it.name == name } }
            for ((name, pair) in fields + extra.map { (n, v) -> n to (null to v) }) {
                val out = convert(pair.second, pair.first, from)
                if (out != null) {
                    converted += name to out
                } else if (pair.first?.required == true || pair.first == declared.firstOrNull()) {
                    return null
                }
            }
            return converted.takeIf { it.isNotEmpty() }?.let { OutMap(it) }
        }

        private fun bodyOf(
            part: PortablePart,
            path: String,
        ): String {
            val type = part.ref.type
            val headings = declarations.headings(type)
            val segments = mutableListOf<String>()
            portraitLine(part, path)?.let { segments += it }
            for (section in declarations.sections(type)) {
                sectionText(part, section, path, headings)?.let { segments += it }
            }
            val lines =
                linkLines[part.ref]
                    .orEmpty()
                    .sortedWith(compareBy({ it.reading }, { paths.getValue(it.other) }))
                    .map { line -> lineOf(line, path) }
                    .distinct()
            segments +=
                buildString {
                    append(MarkdownBody.headingLine(PackageLayout.LINKS_HEADING))
                    if (lines.isNotEmpty()) append("\n\n").append(lines.joinToString("\n"))
                }
            return segments.joinToString("\n\n") + "\n"
        }

        private fun lineOf(
            line: LinkLine,
            from: String,
        ): String {
            val link = InlineLinks.link(MentionTarget(labelOf(line.other), paths.getValue(line.other)), from)
            return if (line.inverted) "- $link → ${line.reading}" else "- ${line.reading}: $link"
        }

        private fun portraitLine(
            part: PortablePart,
            path: String,
        ): String? {
            val key = declarations.keys(part.ref.type).firstOrNull { it.kind == PortableKind.IMAGE } ?: return null
            val id = (part.header[key.name] as? PortableValue.Image)?.id ?: return null
            val image = imagePaths[id] ?: return null
            val destination = PackagePaths.destination(PackagePaths.relative(path, image))
            return "![${PackageLayout.PORTRAIT_ALT}]($destination)"
        }

        private fun sectionText(
            part: PortablePart,
            section: PortableSection,
            path: String,
            headings: Set<String>,
        ): String? {
            val text = part.texts.firstOrNull { it.heading == section.heading.ifEmpty { null } } ?: return null
            if (section.copies) return copiesText(text, section.heading, path, headings)
            if (text.markdown.isBlank()) return null
            val body = MarkdownBody.escape(InlineLinks.export(text.markdown, path, ::lookup), headings)
            return if (section.heading.isEmpty()) body else MarkdownBody.headingLine(section.heading) + "\n\n" + body
        }

        private fun copiesText(
            text: PortableText,
            heading: String,
            path: String,
            headings: Set<String>,
        ): String? {
            if (text.copies.isEmpty()) return null
            val blocks =
                text.copies.map { copy ->
                    val target = copy.source?.let { ref -> paths[ref] }
                    val title =
                        if (target != null) {
                            InlineLinks.link(MentionTarget(copy.sourceName, target), path)
                        } else {
                            copy.sourceName.replace(Regex("\\s*[\\r\\n]+\\s*"), " ")
                        }
                    val body =
                        MarkdownBody.escape(
                            InlineLinks.export(copy.markdown, path, ::lookup),
                            headings,
                            subheadings = true,
                        )
                    "### $title\n\n$body"
                }
            return (listOf(MarkdownBody.headingLine(heading)) + blocks).joinToString("\n\n")
        }

        fun campaignFile(): RenderedFile {
            val header =
                OutMap(
                    buildList {
                        add("formato" to OutRaw(PackageLayout.FORMAT_VERSION.toString()))
                        add("alcance" to OutString("completa"))
                        add("nombre" to OutString(model.campaignName))
                        if (model.images.isNotEmpty()) {
                            add("imagenes" to OutList(model.images.sortedBy { it.id.toString() }.map(::imageEntry)))
                        }
                    },
                )
            val segments = mutableListOf<String>()
            val description = model.description?.trim().orEmpty()
            if (description.isNotEmpty()) {
                val headings = setOf(PackageLayout.DESCRIPTION_HEADING, PackageLayout.INDEX_HEADING)
                segments +=
                    MarkdownBody.headingLine(PackageLayout.DESCRIPTION_HEADING) + "\n\n" +
                    MarkdownBody.escape(description, headings)
            }
            segments += index()
            return RenderedFile(
                PackageLayout.CAMPAIGN_FILE,
                frontMatter.write(header) + "\n" + segments.joinToString("\n\n") + "\n",
            )
        }

        private fun imageEntry(image: PackageImage): OutMap =
            OutMap(
                listOf(
                    "id" to OutString(image.id.toString()),
                    "nombre" to OutString(image.name),
                    "fichero" to OutString(imagePaths.getValue(image.id)),
                    "subida" to OutRaw(image.uploadedAt.toString()),
                ),
            )

        private fun index(): String {
            val blocks =
                declarations.entries.mapNotNull { folder ->
                    val refs = model.parts.map { it.ref }.filter { it.type == folder.type }
                    if (refs.isEmpty()) return@mapNotNull null
                    val links =
                        refs
                            .sortedWith(compareBy({ nameOf(it).lowercase() }, { paths.getValue(it) }))
                            .map {
                                "- " +
                                    InlineLinks.link(
                                        MentionTarget(labelOf(it), paths.getValue(it)),
                                        PackageLayout.CAMPAIGN_FILE,
                                    )
                            }
                    "### ${folder.label}\n\n" + links.joinToString("\n")
                }
            return (listOf(MarkdownBody.headingLine(PackageLayout.INDEX_HEADING)) + blocks).joinToString("\n\n")
        }
    }
}
