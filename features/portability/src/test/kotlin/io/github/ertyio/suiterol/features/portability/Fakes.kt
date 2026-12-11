// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("LongMethod", "LongParameterList", "MaxLineLength")

package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.adapters.files.ZipPackageArchives
import io.github.ertyio.suiterol.adapters.markdown.YamlFrontMatter
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkReading
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableProblem
import io.github.ertyio.suiterol.core.entitygraph.PortableSection
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.portability.application.CampaignIndex
import io.github.ertyio.suiterol.features.portability.application.CampaignInfo
import io.github.ertyio.suiterol.features.portability.application.CampaignPorting
import io.github.ertyio.suiterol.features.portability.application.ImageCheck
import io.github.ertyio.suiterol.features.portability.application.MentionLinks
import io.github.ertyio.suiterol.features.portability.application.NewCampaign
import io.github.ertyio.suiterol.features.portability.application.NewCampaigns
import io.github.ertyio.suiterol.features.portability.application.PackageImages
import io.github.ertyio.suiterol.features.portability.application.PackageInput
import io.github.ertyio.suiterol.features.portability.application.PackageOutput
import io.github.ertyio.suiterol.features.portability.application.PortingContext
import io.github.ertyio.suiterol.features.portability.domain.FileNames
import io.github.ertyio.suiterol.features.portability.domain.PackageImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import kotlin.time.Instant
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry as TypePlacement

/** A fake contributor that stores the parts it is given and gives them back (its declarations are plan 013 section 3). */
class FakeContributor(
    private val keys: Map<EntityType, List<PortableKey>>,
    private val sections: Map<EntityType, List<PortableSection>>,
    private val names: Boolean = false,
) : PortableContributor {
    val stored = mutableListOf<PortablePart>()
    val imports = mutableListOf<List<PortablePart>>()
    var problems: (List<PortablePart>) -> List<PortableProblem> = { emptyList() }
    var onImport: () -> Unit = {}
    var seenRefs: Set<EntityRef> = emptySet()

    override fun keys(type: EntityType) = keys[type].orEmpty()

    override fun sections(type: EntityType) = sections[type].orEmpty()

    override fun export(): List<PortablePart> = stored.toList()

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> {
        seenRefs = packageRefs
        return problems(parts)
    }

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) {
        onImport()
        imports += parts
        stored += parts
    }

    override fun nameOf(part: PortablePart): String? =
        if (!names) {
            null
        } else if (part.ref.type == EntityType.INFORMATION) {
            part.header.text("titulo") ?: FileNames.firstWords(
                part.texts
                    .firstOrNull()
                    ?.markdown
                    .orEmpty(),
            )
        } else {
            part.header.text("nombre")
        }
}

private fun key(
    name: String,
    kind: PortableKind,
    required: Boolean = false,
    choices: List<String> = emptyList(),
    targets: Set<EntityType> = emptySet(),
    entry: List<PortableKey> = emptyList(),
    reading: LinkReading? = null,
) = PortableKey(name, kind, required, choices, targets, entry, reading, help = "Ayuda de $name.")

private val ALL_TYPES = EntityType.entries.toSet()
private val LAST = listOf(key("creado", PortableKind.MOMENT), key("modificado", PortableKind.MOMENT))
private val ORG = setOf(EntityType.ORGANIZATION)
private val LOC = setOf(EntityType.LOCATION)
private val PCS = setOf(EntityType.PC)
private val LINK_ID = key("id", PortableKind.TEXT)
private val HOLDERS = key("destacada_por", PortableKind.REFERENCE_LIST, targets = PCS)

private fun fixedKey(
    name: String,
    targets: Set<EntityType>,
    reading: LinkReading,
) = key(
    name,
    PortableKind.REFERENCE_LIST,
    targets = targets,
    entry = listOf(LINK_ID, key("destino", PortableKind.REFERENCE, required = true, targets = targets), HOLDERS),
    reading = reading,
)

private val NAME = key("nombre", PortableKind.TEXT, required = true)
private val DISAMBIGUATOR = key("distintivo", PortableKind.TEXT)
private val TAGS = key("tipos", PortableKind.TEXT_LIST)
private val ROLES = key("roles", PortableKind.TEXT_LIST)

/** The declarations of the owners (one contributor for every type), as plan 013 section 3 lists them. */
fun ownerContributor(): FakeContributor =
    FakeContributor(
        keys =
            mapOf(
                EntityType.PC to
                    listOf(
                        NAME,
                        DISAMBIGUATOR,
                        key("jugador", PortableKind.TEXT),
                        key("activo", PortableKind.FLAG),
                        ROLES,
                    ) +
                    LAST,
                EntityType.NPC to
                    listOf(
                        NAME,
                        DISAMBIGUATOR,
                        ROLES,
                        key(
                            "relacion_con_la_party",
                            PortableKind.CHOICE,
                            choices = listOf("desconocido", "aliado", "acompañante", "ex-acompañante", "enemigo"),
                        ),
                        key(
                            "estado_narrativo",
                            PortableKind.CHOICE,
                            choices = listOf("vivo", "herido", "desaparecido", "muerto"),
                        ),
                        key("retrato", PortableKind.IMAGE),
                    ) + LAST,
                EntityType.LOCATION to
                    listOf(NAME, DISAMBIGUATOR, TAGS, key("dentro_de", PortableKind.REFERENCE, targets = LOC)) + LAST,
                EntityType.ORGANIZATION to listOf(NAME, DISAMBIGUATOR, TAGS) + LAST,
                EntityType.WORLD_CONCEPT to listOf(NAME, DISAMBIGUATOR, TAGS) + LAST,
                EntityType.INFORMATION to
                    listOf(
                        key("titulo", PortableKind.TEXT),
                        key("borrador", PortableKind.FLAG),
                        key("rumor", PortableKind.FLAG),
                    ) +
                    LAST,
                EntityType.CHARACTER_CLASS to listOf(NAME) + LAST,
            ),
        sections =
            mapOf(
                EntityType.PC to
                    listOf(
                        PortableSection("Descripción corta", MentionField.DESCRIPTION, "d", order = 10),
                        PortableSection("Vínculos", MentionField.BONDS, "v", order = 20),
                    ),
                EntityType.NPC to
                    listOf(
                        PortableSection("Descripción", MentionField.DESCRIPTION, "d", order = 10),
                        PortableSection("Motivaciones", null, "m", order = 20),
                        PortableSection("Secreto (solo DM)", MentionField.SECRET, "s", order = 90),
                    ),
                EntityType.LOCATION to
                    listOf(
                        PortableSection("Descripción", MentionField.DESCRIPTION, "d", order = 10),
                        PortableSection("Secreto (solo DM)", MentionField.SECRET, "s", order = 90),
                    ),
                EntityType.ORGANIZATION to
                    listOf(
                        PortableSection("Descripción", MentionField.DESCRIPTION, "d", order = 10),
                        PortableSection("Secreto (solo DM)", MentionField.SECRET, "s", order = 90),
                    ),
                EntityType.WORLD_CONCEPT to
                    listOf(
                        PortableSection("Descripción", MentionField.DESCRIPTION, "d", order = 10),
                        PortableSection("Secreto (solo DM)", MentionField.SECRET, "s", order = 90),
                    ),
                EntityType.INFORMATION to listOf(PortableSection("", MentionField.TEXT, "t", order = 10)),
            ),
        names = true,
    )

/** The declarations of `links`. */
fun linksContributor(): FakeContributor =
    FakeContributor(
        keys =
            mapOf(
                EntityType.PC to
                    listOf(
                        fixedKey("conoce", LOC, LinkReading("conoce", "la conocen")),
                        fixedKey("miembro_de", ORG, LinkReading("miembro de", "miembros")),
                        fixedKey("clases", setOf(EntityType.CHARACTER_CLASS), LinkReading("clase", "la tienen")),
                        relations(),
                    ),
                EntityType.NPC to
                    listOf(
                        fixedKey("frecuenta", LOC, LinkReading("frecuenta", "la frecuentan")),
                        fixedKey("miembro_de", ORG, LinkReading("miembro de", "miembros")),
                        fixedKey("clases", setOf(EntityType.CHARACTER_CLASS), LinkReading("clase", "la tienen")),
                        attitudes(),
                        relations(),
                    ),
                EntityType.LOCATION to listOf(relations()),
                EntityType.ORGANIZATION to
                    listOf(fixedKey("opera_en", LOC, LinkReading("opera en", "operan aquí")), relations()),
                EntityType.INFORMATION to
                    listOf(
                        fixedKey(
                            "sobre",
                            setOf(
                                EntityType.PC,
                                EntityType.NPC,
                                EntityType.LOCATION,
                                EntityType.ORGANIZATION,
                                EntityType.CHARACTER_CLASS,
                                EntityType.WORLD_CONCEPT,
                            ),
                            LinkReading("sobre", "información"),
                        ),
                        relations(),
                    ),
                EntityType.CHARACTER_CLASS to listOf(relations()),
                EntityType.WORLD_CONCEPT to listOf(relations()),
            ),
        sections = emptyMap(),
    )

private fun attitudes() =
    key(
        "actitudes",
        PortableKind.ENTRY_LIST,
        entry =
            listOf(
                LINK_ID,
                key("pj", PortableKind.REFERENCE, required = true, targets = PCS),
                key(
                    "actitud",
                    PortableKind.CHOICE,
                    required = true,
                    choices = listOf("confía", "neutral", "desconfía", "hostil"),
                ),
                key("nota", PortableKind.TEXT),
                HOLDERS,
            ),
        reading = LinkReading("actitud hacia", "actitud de"),
    )

private fun relations() =
    key(
        "relaciones",
        PortableKind.ENTRY_LIST,
        entry =
            listOf(
                LINK_ID,
                key("destino", PortableKind.REFERENCE, required = true, targets = ALL_TYPES),
                key("etiqueta", PortableKind.TEXT, required = true),
                key("etiqueta_inversa", PortableKind.TEXT),
                key("categorias", PortableKind.TEXT_LIST),
                key("vigencia", PortableKind.CHOICE, choices = listOf("vigente", "pasada", "futura")),
                key("borrador", PortableKind.FLAG),
                key("destacada", PortableKind.FLAG),
                key("descripcion", PortableKind.LONG_TEXT),
                HOLDERS,
                key("creado", PortableKind.MOMENT),
                key("modificado", PortableKind.MOMENT),
            ),
    )

/** The declarations of `knowledge`. */
fun knowledgeContributor(): FakeContributor {
    val blocks =
        setOf(EntityType.LOCATION, EntityType.ORGANIZATION, EntityType.CHARACTER_CLASS, EntityType.WORLD_CONCEPT)
    val block = listOf(PortableSection("Conocimiento común", MentionField.COMMON_KNOWLEDGE, "c", order = 50))
    return FakeContributor(
        keys =
            blocks.associateWith { listOf(key("conocimiento_comun_modificado", PortableKind.MOMENT)) } +
                (
                    EntityType.PC to
                        listOf(
                            key(
                                "sabe",
                                PortableKind.ENTRY_LIST,
                                entry =
                                    listOf(
                                        key("origen", PortableKind.REFERENCE, targets = blocks),
                                        key("origen_id", PortableKind.TEXT),
                                        key("nombre_origen", PortableKind.TEXT, required = true),
                                        key("copiado", PortableKind.MOMENT, required = true),
                                    ),
                            ),
                        )
                ),
        sections =
            blocks.associateWith { block } +
                (EntityType.PC to listOf(PortableSection("Lo que sabe", null, "l", copies = true, order = 30))),
    )
}

/** The three fake contributors in the order the real wiring lists them. */
fun fakeContributors(): List<FakeContributor> = listOf(ownerContributor(), linksContributor(), knowledgeContributor())

/** Images of a fake campaign. */
class FakeImages : PackageImages {
    val stored = LinkedHashMap<Uuid, Pair<PackageImage, ByteArray>>()

    override fun all(): List<PackageImage> = stored.values.map { it.first }.sortedBy { it.id.toString() }

    override fun bytes(id: Uuid): ByteArray = stored.getValue(id).second

    override fun check(bytes: ByteArray): ImageCheck =
        if (bytes.size >= PNG.size && bytes.take(PNG.size) == PNG.toList()) {
            ImageCheck.Valid("png")
        } else {
            ImageCheck.Invalid("no es una imagen PNG, JPEG ni WebP")
        }

    override fun digest(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
            "%02x".format(it)
        }

    override fun import(
        id: Uuid,
        name: String,
        uploadedAt: Instant,
        bytes: ByteArray,
    ) {
        stored[id] = PackageImage(id, name, "png", uploadedAt) to bytes
    }

    companion object {
        val PNG = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

        /** A valid image whose content depends on [seed]. */
        fun png(seed: Int): ByteArray = PNG + byteArrayOf(seed.toByte())
    }
}

/** A fake campaign porting: one set of contributors and images for the campaign and a detached context. */
class FakePorting(
    private val contributors: List<PortableContributor>,
    private val images: FakeImages = FakeImages(),
    private val campaign: CampaignInfo = CampaignInfo("La Costa Rota", "Una costa de naufragios y gremios."),
    private val packageEntries: List<TypePlacement> = SampleFixture.entries(),
) : CampaignPorting {
    val synced = mutableListOf<Triple<EntityRef, MentionField, String>>()
    var rebuilt = 0
    val order = mutableListOf<String>()

    private fun context(withCampaign: Boolean) =
        object : PortingContext {
            override val campaign: CampaignInfo? = this@FakePorting.campaign.takeIf { withCampaign }
            override val contributors: List<PortableContributor> = this@FakePorting.contributors
            override val packageEntries: List<TypePlacement> = this@FakePorting.packageEntries
            override val images: PackageImages = this@FakePorting.images
            override val transactions =
                object : TransactionRunner {
                    override fun <T> inTransaction(block: () -> T): T {
                        order += "begin"
                        return block().also { order += "commit" }
                    }
                }
            override val mentions = MentionLinks { ref, field, markdown -> synced += Triple(ref, field, markdown) }
            override val index = CampaignIndex { rebuilt++ }
        }

    override fun <T> run(
        campaignId: Uuid,
        block: (PortingContext) -> T,
    ): T = block(context(withCampaign = true))

    override fun <T> detached(block: (PortingContext) -> T): T = block(context(withCampaign = false))
}

/** Fake creation of the campaign of an import. */
class FakeNewCampaigns : NewCampaigns {
    val events = mutableListOf<String>()
    private var last: NewCampaign? = null

    override fun prepare(
        name: String,
        description: String?,
    ): NewCampaign =
        NewCampaign(Uuid.generateV7(), name).also {
            events += "prepare $name | $description"
            last = it
        }

    override fun publish(campaign: NewCampaign): NewCampaign = campaign.also { events += "publish" }

    override fun discard(campaign: NewCampaign) {
        events += "discard"
    }
}

/** The temporary folder and the real adapters of a test. */
class Harness(
    val contributors: List<FakeContributor> = fakeContributors(),
    val images: FakeImages = FakeImages(),
) {
    val temp: Path = Files.createTempDirectory("portability-test")
    val archives = ZipPackageArchives(temp.resolve("tmp"))
    val frontMatter = YamlFrontMatter()
    val porting = FakePorting(contributors, images)
    val newCampaigns = FakeNewCampaigns()

    fun input(bytes: ByteArray): PackageInput {
        val stream = ByteArrayInputStream(bytes)
        return PackageInput { buffer -> stream.read(buffer) }
    }

    fun leftovers(): List<Path> =
        temp.resolve("tmp").let {
            if (Files.exists(it)) Files.list(it).use { s -> s.toList() } else emptyList()
        }

    fun clean() {
        temp.toFile().deleteRecursively()
    }

    /** Builds a zip from [files] (path to content), in the order given. */
    fun zip(files: Map<String, ByteArray>): ByteArray {
        val builder = archives.newPackage()
        for ((path, content) in files) builder.bytes(path, content)
        val out = ByteArrayOutputStream()
        builder.finish().use { it.writeTo(PackageOutput { b, o, l -> out.write(b, o, l) }) }
        return out.toByteArray()
    }

    /** Reads a zip into path to bytes, in archive order. */
    fun unzip(bytes: ByteArray): LinkedHashMap<String, ByteArray> {
        val files = LinkedHashMap<String, ByteArray>()
        archives.receive(input(bytes), Long.MAX_VALUE).use { pack ->
            for (entry in pack.entries()) files[entry.path] = pack.bytes(entry.path, Int.MAX_VALUE.toLong() - 1)
        }
        return files
    }
}
