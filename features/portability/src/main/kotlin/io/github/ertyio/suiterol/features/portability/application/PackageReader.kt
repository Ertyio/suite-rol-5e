// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("LoopWithTooManyJumpStatements", "ReturnCount", "SwallowedException", "TooManyFunctions")

package io.github.ertyio.suiterol.features.portability.application

import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.PortableCopy
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableSection
import io.github.ertyio.suiterol.core.entitygraph.PortableText
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.portability.domain.BodyCopy
import io.github.ertyio.suiterol.features.portability.domain.CampaignFile
import io.github.ertyio.suiterol.features.portability.domain.FormatDeclarations
import io.github.ertyio.suiterol.features.portability.domain.FrontMatter
import io.github.ertyio.suiterol.features.portability.domain.FrontMatterException
import io.github.ertyio.suiterol.features.portability.domain.FrontMatterResult
import io.github.ertyio.suiterol.features.portability.domain.HeaderReader
import io.github.ertyio.suiterol.features.portability.domain.InlineLinks
import io.github.ertyio.suiterol.features.portability.domain.IssueSink
import io.github.ertyio.suiterol.features.portability.domain.LinkLookup
import io.github.ertyio.suiterol.features.portability.domain.LinkResolver
import io.github.ertyio.suiterol.features.portability.domain.MarkdownBody
import io.github.ertyio.suiterol.features.portability.domain.NamedEntity
import io.github.ertyio.suiterol.features.portability.domain.PackageLayout
import io.github.ertyio.suiterol.features.portability.domain.PackagePaths
import io.github.ertyio.suiterol.features.portability.domain.ParsedBody
import io.github.ertyio.suiterol.features.portability.domain.YamlMap
import io.github.ertyio.suiterol.features.portability.domain.YamlScalar
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry as TypePlacement

/** The largest image of a package: 10 MiB (spec 012 FR-002, spec 013 FR-017). */
internal const val IMAGE_LIMIT = 10L * 1024 * 1024

private const val TEXT_LIMIT_LABEL = "10 MB"

/** The entry paths of a package by what they are. */
private class Scan(
    val entities: List<Pair<String, TypePlacement>>,
    val images: Set<String>,
    val hasCampaign: Boolean,
)

/** An entity file whose header is valid YAML: its place, its id and its content as read. */
private class RawEntity(
    val path: String,
    val ref: EntityRef,
    val front: FrontMatterResult,
)

private class SectionText(
    val section: PortableSection,
    val markdown: String,
    val line: Int,
    val copies: List<BodyCopy>,
)

private class ReadEntity(
    val raw: RawEntity,
    val header: Map<String, PortableValue>,
    val sections: List<SectionText>,
)

/** What `Campaña.md` says, as read. */
private class CampaignData(
    val name: String,
    val description: String?,
    val images: List<ImageEntry>,
)

private class ImageEntry(
    val line: Int?,
    val id: Uuid?,
    val name: String,
    val path: String,
    val uploadedAt: kotlin.time.Instant?,
)

/**
 * Reads a package into the parts the contributors import, collecting every issue (spec 013 plan 2.3): entries, then
 * `Campaña.md`, the headers, the references, the texts, the owners' checks and the images. Never writes anything.
 */
internal class PackageReader(
    private val frontMatter: FrontMatter,
    private val context: PortingContext,
    private val received: ReceivedPackage,
) {
    private val sink = IssueSink()
    private val declarations = FormatDeclarations(context.contributors, context.packageEntries)

    /** Reads the whole package. */
    fun read(): ReadResult {
        val scan = scan() ?: return ReadResult(sink.report(), null)
        val campaign = readCampaign(scan) ?: return ReadResult(sink.report(), null)
        val raws = parseEntities(scan)
        val images = readImages(campaign, scan)
        val resolver =
            PackageResolver(
                raws.associate { it.path to it.ref },
                images.byPath,
                images.byId,
                declarations.entries.map { it.folder }.toSet(),
            )
        val entities = readEntities(raws, resolver)
        val texts = convertTexts(entities, resolver)
        check(texts)
        val report = sink.report()
        return ReadResult(report, if (report.importable) plan(campaign, images.planned, texts) else null)
    }

    // --- Entries ---

    private fun scan(): Scan? {
        val entries =
            try {
                received.entries()
            } catch (e: DamagedPackage) {
                sink.error(PACKAGE_FILE, null, e.message)
                return null
            }
        val entities = mutableListOf<Pair<String, TypePlacement>>()
        val images = mutableSetOf<String>()
        val seen = mutableSetOf<String>()
        var campaign = false
        for (entry in entries) {
            val path = entry.path
            when {
                entry.unsafe -> sink.error(path, null, UNSAFE_PATH)
                entry.directory || isHidden(path) -> Unit
                !seen.add(path) -> sink.error(path, null, "el paquete tiene este fichero más de una vez")
                path == PackageLayout.CAMPAIGN_FILE -> campaign = true
                path == PackageLayout.FORMAT_FILE || path == PackageLayout.SCHEMA_FILE -> Unit
                else -> classify(path, entities, images)
            }
        }
        return Scan(entities.sortedBy { it.first }, images, campaign)
    }

    private fun classify(
        path: String,
        entities: MutableList<Pair<String, TypePlacement>>,
        images: MutableSet<String>,
    ) {
        val parts = path.split('/')
        val folder = if (parts.size == 2) declarations.entryInFolder(parts[0]) else null
        when {
            folder != null && parts[1].endsWith(PackageLayout.ENTITY_EXTENSION) -> entities += path to folder
            parts.size == 2 && parts[0] == PackageLayout.IMAGES_FOLDER -> images += path
            else -> sink.warning(path, null, "no está en el sitio que le corresponde en el formato; se ignora")
        }
    }

    private fun isHidden(path: String): Boolean = path.split('/').any { it.startsWith(".") || it == "__MACOSX" }

    private fun readText(path: String): String? =
        try {
            received.text(path).replace("\r\n", "\n").replace('\r', '\n')
        } catch (e: EntryTooLarge) {
            sink.error(path, null, "el fichero supera el límite de $TEXT_LIMIT_LABEL")
            null
        } catch (e: DamagedPackage) {
            sink.error(path, null, e.message)
            null
        }

    private fun readFrontMatter(
        path: String,
        text: String,
    ): FrontMatterResult? =
        try {
            frontMatter.read(text)
        } catch (e: FrontMatterException) {
            sink.error(path, e.line, e.message)
            null
        }

    // --- Campaña.md ---

    private fun readCampaign(scan: Scan): CampaignData? {
        val path = PackageLayout.CAMPAIGN_FILE
        if (!scan.hasCampaign) {
            sink.error(path, null, "falta Campaña.md, el fichero con el nombre y las imágenes de la campaña")
            return null
        }
        val front = readText(path)?.let { readFrontMatter(path, it) }
        if (front == null) return CampaignData("", null, emptyList())
        val version = versionOf(front.header)
        if (version != null && version > PackageLayout.FORMAT_VERSION) {
            sink.error(
                path,
                front.header.lineOf("formato"),
                "Este fichero es de una versión más nueva de la aplicación",
            )
            return null
        }
        val header = HeaderReader(path, sink, NoReferences, declarations::tipoOf).read(CampaignFile.KEYS, front.header)
        checkVersion(front.header, header)
        if (header.text("alcance") == CampaignFile.SCOPE_PARTIAL) {
            sink.warning(
                path,
                front.header.lineOf("alcance"),
                "alcance: parcial; el paquete se importa como una campaña completa",
            )
        }
        val body = MarkdownBody.parse(front.body, front.bodyStartLine, CampaignFile.HEADINGS, null)
        val description = body.sections.firstOrNull { it.heading == PackageLayout.DESCRIPTION_HEADING }?.markdown
        return campaignData(header, description?.takeIf { it.isNotBlank() })
    }

    private fun versionOf(header: YamlMap): Int? =
        (header.entries.firstOrNull { it.key == "formato" }?.value as? YamlScalar)?.text?.trim()?.toIntOrNull()

    private fun checkVersion(
        yaml: YamlMap,
        header: Map<String, PortableValue>,
    ) {
        if (header.text("formato") != null && versionOf(yaml).let { it == null || it < 1 }) {
            sink.error(PackageLayout.CAMPAIGN_FILE, yaml.lineOf("formato"), "«formato» debe ser un número desde 1")
        }
    }

    private fun campaignData(
        header: Map<String, PortableValue>,
        description: String?,
    ): CampaignData {
        val path = PackageLayout.CAMPAIGN_FILE
        val name = header.text("nombre").orEmpty().trim()
        if (name.length > TextRules.NAME_MAX) {
            sink.error(path, header["nombre"]?.line, "«nombre» admite como máximo ${TextRules.NAME_MAX} caracteres")
        }
        if (description != null && description.length > TextRules.CAMPAIGN_DESCRIPTION_MAX) {
            sink.error(path, null, "La descripción admite como máximo ${TextRules.CAMPAIGN_DESCRIPTION_MAX} caracteres")
        }
        val images =
            (header["imagenes"] as? PortableValue.Items)?.values.orEmpty().filterIsInstance<PortableValue.Entry>().map {
                imageEntry(it)
            }
        return CampaignData(name, description, images)
    }

    private fun imageEntry(entry: PortableValue.Entry): ImageEntry {
        val id = entry.fields.text("id")?.let { runCatching { Uuid.parse(it.trim()) }.getOrNull() }
        if (entry.fields.text("id") != null && id == null) {
            sink.error(PackageLayout.CAMPAIGN_FILE, entry.fields["id"]?.line, "«id» no es un UUID válido")
        }
        val uploaded = (entry.fields["subida"] as? PortableValue.Moment)?.value
        return ImageEntry(
            entry.line,
            id,
            entry.fields.text("nombre").orEmpty(),
            entry.fields.text("fichero").orEmpty(),
            uploaded,
        )
    }

    private fun YamlMap.lineOf(key: String): Int? = entries.firstOrNull { it.key == key }?.keyLine

    // --- Entities ---

    private fun parseEntities(scan: Scan): List<RawEntity> {
        val ids = HashMap<Uuid, String>()
        val raws = mutableListOf<RawEntity>()
        for ((path, folder) in scan.entities) {
            val front = readText(path)?.let { readFrontMatter(path, it) } ?: continue
            val tipo = checkTipo(path, folder, front.header) ?: continue
            val id = idOf(path, front.header, ids) ?: continue
            raws += RawEntity(path, EntityRef(folder.type, id), front)
            ids[id] = path
            check(tipo.isNotEmpty())
        }
        return raws
    }

    private fun checkTipo(
        path: String,
        folder: TypePlacement,
        header: YamlMap,
    ): String? {
        val entry = header.entries.firstOrNull { it.key == "tipo" }
        val tipo = (entry?.value as? YamlScalar)?.takeUnless { it.isNull }?.text
        val known = declarations.entries.joinToString(", ") { it.tipo }
        return when {
            tipo == null -> {
                sink.error(path, null, "falta la clave «tipo». Valores: $known")
                null
            }

            declarations.entryWithTipo(tipo) == null -> {
                sink.error(path, entry.keyLine, "«tipo» no admite «$tipo». Valores: $known")
                null
            }

            tipo != folder.tipo -> {
                sink.error(
                    path,
                    entry.keyLine,
                    "«tipo» es «$tipo», pero la carpeta ${folder.folder}/ es para «${folder.tipo}»",
                )
                null
            }

            else -> {
                tipo
            }
        }
    }

    /** The id of the file: the written one, or a new one; null when it is not valid or repeated (an error). */
    private fun idOf(
        path: String,
        header: YamlMap,
        ids: Map<Uuid, String>,
    ): Uuid? {
        val entry = header.entries.firstOrNull { it.key == "id" }
        val scalar = (entry?.value as? YamlScalar)?.takeUnless { it.isNull } ?: return Uuid.generateV7()
        val id = runCatching { Uuid.parse(scalar.text.trim()) }.getOrNull()
        val other = id?.let { ids[it] }
        return when {
            id == null -> {
                sink.error(path, scalar.line, "«id» no es un UUID válido: «${scalar.text}»")
                null
            }

            other != null -> {
                sink.error(path, scalar.line, "«id» repetido: «${scalar.text}» ya es el de «$other»")
                null
            }

            else -> {
                id
            }
        }
    }

    private fun readEntities(
        raws: List<RawEntity>,
        resolver: PackageResolver,
    ): List<ReadEntity> =
        raws.map { raw ->
            val type = raw.ref.type
            val header =
                HeaderReader(raw.path, sink, resolver, declarations::tipoOf)
                    .read(declarations.keys(type), raw.front.header, setOf("id", "tipo"), MISPLACED_KEYS)
            val body =
                MarkdownBody.parse(
                    raw.front.body,
                    raw.front.bodyStartLine,
                    declarations.headings(type),
                    declarations.copiesHeading(type),
                )
            ReadEntity(raw, header, sectionsOf(raw, body))
        }

    private fun sectionsOf(
        raw: RawEntity,
        body: ParsedBody,
    ): List<SectionText> {
        val sections = declarations.sections(raw.ref.type)
        if (sections.none { it.heading.isEmpty() }) warnStray(raw, body)
        return sections.mapNotNull { section ->
            when {
                section.heading.isEmpty() -> {
                    body.preamble.takeIf { it.isNotBlank() }?.let {
                        SectionText(
                            section,
                            it,
                            body.preambleLine,
                            emptyList(),
                        )
                    }
                }

                section.copies -> {
                    body.copies.takeIf { it.isNotEmpty() }?.let {
                        SectionText(
                            section,
                            "",
                            body.copies.first().line,
                            it,
                        )
                    }
                }

                else -> {
                    body.sections.firstOrNull { it.heading == section.heading && it.markdown.isNotBlank() }?.let {
                        SectionText(section, it.markdown, it.line, emptyList())
                    }
                }
            }
        }
    }

    /** The text before the first section is only the portrait line; anything else is ignored with a warning. */
    private fun warnStray(
        raw: RawEntity,
        body: ParsedBody,
    ) {
        val lines = body.preamble.split("\n")
        val stray = lines.indexOfFirst { it.isNotBlank() && !it.trim().startsWith("![${PackageLayout.PORTRAIT_ALT}](") }
        if (stray >= 0 && body.preamble.isNotBlank()) {
            sink.warning(raw.path, body.preambleLine + stray, "el texto antes de la primera sección se ignora")
        }
    }

    // --- Texts ---

    private fun convertTexts(
        entities: List<ReadEntity>,
        resolver: PackageResolver,
    ): List<Pair<ReadEntity, List<PortableText>>> {
        val names = namesOf(entities)
        return entities.map { entity ->
            val raw = entity.raw
            val links =
                LinkResolver(
                    self = raw.ref,
                    byId = { id -> resolver.entityById(id)?.let { NamedEntity(it, names.getValue(it)) } },
                    byDestination = { destination -> lookup(destination, raw.path, resolver, names) },
                )
            entity to entity.sections.map { convert(raw, it, links, resolver) }
        }
    }

    private fun namesOf(entities: List<ReadEntity>): Map<EntityRef, String> =
        entities.associate { entity ->
            val texts = entity.sections.map { PortableText(it.section.heading.ifEmpty { null }, it.markdown) }
            val part = PortablePart(entity.raw.ref, entity.header, texts)
            entity.raw.ref to
                (declarations.nameOf(part) ?: entity.header.text("nombre") ?: entity.header.text("titulo") ?: "")
        }

    private fun lookup(
        destination: String,
        from: String,
        resolver: PackageResolver,
        names: Map<EntityRef, String>,
    ): LinkLookup {
        val ref = resolver.entityAt(destination, from)
        return when {
            ref != null -> LinkLookup.Found(NamedEntity(ref, names.getValue(ref)))
            resolver.isEntityPath(destination, from) -> LinkLookup.Absent
            else -> LinkLookup.Other
        }
    }

    private fun convert(
        raw: RawEntity,
        section: SectionText,
        links: LinkResolver,
        resolver: PackageResolver,
    ): PortableText {
        val heading = section.section.heading.ifEmpty { null }
        if (section.section.copies) {
            return PortableText(heading, "", section.copies.map { copyOf(raw, it, links, resolver) })
        }
        if (section.section.field == null) return PortableText(heading, section.markdown)
        return PortableText(heading, importText(raw.path, section.markdown, section.line, links))
    }

    private fun importText(
        path: String,
        markdown: String,
        line: Int,
        links: LinkResolver,
    ): String {
        val imported = InlineLinks.import(markdown, links)
        imported.warnings.forEach { sink.warning(path, line + it.lineOffset, it.message) }
        return imported.markdown
    }

    private fun copyOf(
        raw: RawEntity,
        copy: BodyCopy,
        links: LinkResolver,
        resolver: PackageResolver,
    ): PortableCopy {
        val source = copy.destination?.let { resolver.entity(it, raw.path) }
        if (copy.destination != null && source == null) {
            sink.warning(raw.path, copy.line, "no existe «${copy.destination}»; no se crea el vínculo")
        }
        return PortableCopy(
            source,
            source?.id ?: Uuid.NIL,
            copy.name,
            importText(raw.path, copy.markdown, copy.line + 1, links),
        )
    }

    // --- Owners' checks ---

    private fun check(texts: List<Pair<ReadEntity, List<PortableText>>>) {
        val broken = sink.errorPaths
        val parts =
            texts
                .filter { (entity, _) -> entity.raw.path !in broken }
                .map { (entity, list) -> PortablePart(entity.raw.ref, entity.header, list) }
        if (parts.isEmpty()) return
        val paths = texts.associate { (entity, _) -> entity.raw.ref to entity.raw.path }
        val refs = parts.map { it.ref }.toSet()
        val pathsById = paths.mapKeys { it.key.id }
        val names = namesOf(texts.map { it.first })
        for (contributor in context.contributors) {
            for (problem in contributor.check(partsFor(contributor, parts), refs)) {
                val path = paths[problem.ref] ?: PackageLayout.CAMPAIGN_FILE
                val message = namedIds(pathsOf(problem.message, pathsById), names)
                if (problem.warning) {
                    sink.warning(path, problem.line, message)
                } else {
                    sink.error(path, problem.line, message)
                }
            }
        }
    }

    /** A check names a file by the id of its entity as `{ruta:<uuid>}`; it is shown as the file's path. */
    private fun pathsOf(
        message: String,
        paths: Map<Uuid, String>,
    ): String =
        PATH_TEXT.replace(message) { found -> paths[Uuid.parse(found.groupValues[1].lowercase())] ?: found.value }

    /**
     * A check that cannot see names writes the ids of the package's entities; they are shown by name. One pass over
     * the ids of the original message: an inserted name is never scanned again.
     */
    private fun namedIds(
        message: String,
        names: Map<EntityRef, String>,
    ): String {
        if (names.isEmpty()) return message
        val byId = HashMap<String, String>()
        for ((ref, name) in names) {
            if (name.isNotBlank()) byId.putIfAbsent(ref.id.toString(), name)
        }
        return UUID_TEXT.replace(message) { found -> byId[found.value.lowercase()] ?: found.value }
    }

    // --- Images ---

    private class ImagesRead(
        val planned: List<PlannedImage>,
        val byPath: Map<String, Uuid>,
        val byId: Map<Uuid, Uuid>,
    )

    private fun readImages(
        campaign: CampaignData,
        scan: Scan,
    ): ImagesRead {
        val planned = mutableListOf<PlannedImage>()
        val byPath = HashMap<String, Uuid>()
        val byId = HashMap<Uuid, Uuid>()
        val byDigest = HashMap<String, PlannedImage>()
        for (entry in campaign.images) {
            val path = PackagePaths.normalise(entry.path)
            if (path == null || path !in scan.images) {
                sink.warning(
                    PackageLayout.CAMPAIGN_FILE,
                    entry.line,
                    "no existe «${entry.path}»; se ignora la imagen «${entry.name}»",
                )
                continue
            }
            val id = entry.id ?: Uuid.generateV7()
            if (byId.containsKey(id)) {
                sink.error(PackageLayout.CAMPAIGN_FILE, entry.line, "«id» repetido en las imágenes: «$id»")
                continue
            }
            byId[id] = id
            byPath[path] = id
            val image = PlannedImage(id, entry.name, path, entry.uploadedAt)
            val digest = digestOf(path) ?: continue
            val first = byDigest[digest]
            if (first == null) {
                byDigest[digest] = image
                planned += image
            } else {
                byId[id] = first.id
                byPath[path] = first.id
                sink.warning(path, null, "$path es igual que ${first.path}; se importa una vez")
            }
        }
        for (path in scan.images.filter { it !in byPath }) {
            sink.warning(path, null, "no está en la lista «imagenes» de Campaña.md; se ignora")
        }
        return ImagesRead(planned, byPath, byId)
    }

    /** The digest of the image [path], or null when it is not an acceptable image (an error is recorded). */
    private fun digestOf(path: String): String? {
        val bytes =
            try {
                received.bytes(path, IMAGE_LIMIT)
            } catch (e: DamagedPackage) {
                sink.error(path, null, e.message)
                return null
            }
        if (bytes.size > IMAGE_LIMIT) {
            sink.error(path, null, "la imagen supera el límite de $TEXT_LIMIT_LABEL")
            return null
        }
        return when (val result = context.images.check(bytes)) {
            is ImageCheck.Invalid -> {
                sink.error(path, null, result.message)
                null
            }

            is ImageCheck.Valid -> {
                context.images.digest(bytes)
            }
        }
    }

    // --- Plan ---

    private fun plan(
        campaign: CampaignData,
        images: List<PlannedImage>,
        texts: List<Pair<ReadEntity, List<PortableText>>>,
    ): ImportPlan {
        val parts = texts.map { (entity, list) -> PortablePart(entity.raw.ref, entity.header, list) }
        val mentions =
            texts.flatMap { (entity, list) ->
                val sections = declarations.sections(entity.raw.ref.type)
                list.mapNotNull { text ->
                    val field = sections.firstOrNull { it.heading.ifEmpty { null } == text.heading }?.field
                    if (field == null ||
                        text.markdown.isBlank()
                    ) {
                        null
                    } else {
                        MentionText(entity.raw.ref, field, text.markdown)
                    }
                }
            }
        return ImportPlan(campaign.name, campaign.description, images, parts, mentions)
    }

    private object NoReferences : io.github.ertyio.suiterol.features.portability.domain.ReferenceResolver {
        override fun entity(
            text: String,
            from: String,
        ): EntityRef? = null

        override fun image(
            text: String,
            from: String,
        ): Uuid? = null
    }

    private companion object {
        const val PACKAGE_FILE = "paquete"
        val PATH_TEXT = Regex("\\{ruta:($UUID_PATTERN)}")

        /** Keys that are an error, not a warning, in the files of a type that does not declare them (spec 016). */
        val MISPLACED_KEYS = mapOf("tiene" to "«tiene» solo puede estar en un PJ o un PNJ")
        const val UUID_PATTERN = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
        val UUID_TEXT = Regex(UUID_PATTERN)
        const val UNSAFE_PATH = "la ruta no es válida: sale del paquete, es absoluta, usa «\\» o es un enlace simbólico"
    }
}

/** The part of each entity that [contributor] owns: its keys and the texts of its sections (spec 013 plan 2.3). */
internal fun partsFor(
    contributor: PortableContributor,
    parts: List<PortablePart>,
): List<PortablePart> =
    parts.mapNotNull { part ->
        val type = part.ref.type
        val keys = contributor.keys(type).map { it.name }.toSet()
        val sections = contributor.sections(type).map { it.heading.ifEmpty { null } }
        if (keys.isEmpty() && sections.isEmpty()) {
            null
        } else {
            PortablePart(part.ref, part.header.filterKeys { it in keys }, part.texts.filter { it.heading in sections })
        }
    }
