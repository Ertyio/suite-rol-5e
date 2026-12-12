// SPDX-License-Identifier: AGPL-3.0-or-later
@file:Suppress("ktlint:standard:max-line-length", "LargeClass", "MaxLineLength")

package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortableProblem
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.portability.application.CheckCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.ImportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.ImportedCampaign
import io.github.ertyio.suiterol.features.portability.application.PackageRejected
import io.github.ertyio.suiterol.features.portability.domain.PackageIssue
import io.github.ertyio.suiterol.features.portability.domain.PackageReport
import io.github.ertyio.suiterol.features.portability.domain.StoredMentions
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

private typealias Files = LinkedHashMap<String, ByteArray>

class ImportTest {
    private val source = Harness()
    private val target = Harness()

    @AfterTest
    fun clean() {
        source.clean()
        target.clean()
    }

    /** The files of an export of the sample campaign, as the scenarios take them to edit them. */
    private fun sampleFiles(): Files {
        source.loadSample()
        return source.unzip(source.exportBytes())
    }

    private fun Files.edit(
        path: String,
        from: String,
        to: String,
    ): Files =
        also {
            this[path] =
                getValue(path)
                    .decodeToString()
                    .also { text ->
                        check(from in text) { "no '$from' in $path" }
                    }.replace(from, to)
                    .encodeToByteArray()
        }

    private fun Files.put(
        path: String,
        text: String,
    ): Files = also { this[path] = text.encodeToByteArray() }

    private fun Files.lineOf(
        path: String,
        snippet: String,
    ): Int = getValue(path).decodeToString().lines().indexOfFirst { snippet in it } + 1

    private fun check(files: Files): PackageReport =
        CheckCampaignPackage(target.porting, target.archives, target.frontMatter)(target.input(target.zip(files)))

    private fun import(files: Files): ImportedCampaign = import(target.zip(files))

    private fun import(bytes: ByteArray): ImportedCampaign =
        ImportCampaignPackage(
            target.porting,
            target.archives,
            target.frontMatter,
            target.newCampaigns,
        )(target.input(bytes))

    private fun rejected(files: Files): List<PackageIssue> = assertFailsWith<PackageRejected> { import(files) }.errors

    private fun PackageReport.has(
        path: String,
        line: Int? = null,
        message: String? = null,
        list: List<PackageIssue> = errors,
    ) = assertTrue(
        list.any { it.path == path && (line == null || it.line == line) && (message == null || message in it.message) },
        "no issue of $path line $line saying '$message' in $list",
    )

    private fun assertNothingCreated() {
        assertEquals(emptyList(), target.newCampaigns.events)
        assertTrue(target.contributors.all { it.stored.isEmpty() })
        assertTrue(target.images.stored.isEmpty())
        assertTrue(target.leftovers().isEmpty())
    }

    // --- Round trip ---

    @Test
    fun `importing an export and exporting again gives the same files`() {
        val first = source.exportBytesAfterLoading()

        val imported = import(first)
        val second = target.exportBytes()

        assertEquals("La Costa Rota", imported.name)
        assertEquals(emptyList(), imported.warnings)
        assertEquals(source.unzip(first).keys.toList(), target.unzip(second).keys.toList())
        assertContentEquals(first, second)
    }

    private fun Harness.exportBytesAfterLoading(): ByteArray {
        loadSample()
        return exportBytes()
    }

    @Test
    fun `import prepares the campaign, writes images and contributors in order, rebuilds and publishes`() {
        val order = mutableListOf<String>()
        target.contributors.forEachIndexed { index, c -> c.onImport = { order += "contributor $index" } }
        val bytes = source.exportBytesAfterLoading()

        val imported = import(bytes)

        assertEquals(listOf("contributor 0", "contributor 1", "contributor 2"), order)
        assertEquals(
            listOf("prepare La Costa Rota | Una costa de naufragios y gremios.", "publish"),
            target.newCampaigns.events,
        )
        assertEquals(listOf("begin", "commit"), target.porting.order)
        assertEquals(1, target.porting.rebuilt)
        assertEquals(1, target.images.stored.size)
        assertNotNull(imported.campaignId)
        val elira = EntityRef(EntityType.NPC, Uuid.parse("0197a000-0000-7000-8000-000000000005"))
        assertTrue(
            target.porting.synced.any {
                it.first == elira &&
                    it.second == MentionField.DESCRIPTION &&
                    it.third.contains(
                        StoredMentions.render("Puerto Gris", Uuid.parse("0197a000-0000-7000-8000-000000000002")),
                    )
            },
        )
        assertTrue(target.leftovers().isEmpty())
    }

    @Test
    fun `each contributor receives only its keys and sections of every entity`() {
        import(source.exportBytesAfterLoading())

        val owner =
            target.contributors[0]
                .imports
                .flatten()
                .first {
                    it.ref.id
                        .toString()
                        .endsWith("5")
                }
        val links =
            target.contributors[1]
                .imports
                .flatten()
                .first {
                    it.ref.id
                        .toString()
                        .endsWith("5")
                }

        assertEquals(
            listOf(
                "nombre",
                "distintivo",
                "roles",
                "relacion_con_la_party",
                "estado_narrativo",
                "retrato",
                "creado",
                "modificado",
            ),
            owner.header.keys.toList(),
        )
        assertEquals(listOf("frecuenta", "miembro_de", "clases", "relaciones"), links.header.keys.toList())
        assertEquals(listOf("Descripción", "Motivaciones", "Secreto (solo DM)"), owner.texts.map { it.heading })
        assertTrue(links.texts.isEmpty())
        val kael =
            target.contributors[2]
                .imports
                .flatten()
                .first { it.ref.type == EntityType.PC }
        assertEquals(listOf("Lo que sabe"), kael.texts.map { it.heading })
        assertEquals(
            1,
            kael.texts
                .single()
                .copies.size,
        )
        assertEquals(
            "Gremio de Mercaderes",
            kael.texts
                .single()
                .copies
                .single()
                .sourceName,
        )
    }

    @Test
    fun `checking creates nothing and reports the warnings`() {
        val files =
            sampleFiles().put(
                "pnjs/Varo el Joven.md",
                "---\ntipo: pnj\nnombre: Varo el Joven\nmiembro_de: [organizaciones/Gremio.md]\n---\n",
            )

        val report = check(files)

        assertTrue(report.importable)
        assertEquals(1, report.warnings.size)
        assertEquals(
            PackageIssue("pnjs/Varo el Joven.md", 4, "no existe «organizaciones/Gremio.md»; no se crea el vínculo"),
            report.warnings.single(),
        )
        assertNothingCreated()
    }

    @Test
    fun `an alias mark and a link with another text report nothing`() {
        val files =
            sampleFiles().edit(
                "pnjs/Elira.md",
                "Vive en [Puerto Gris](<../ubicaciones/Puerto Gris.md>).",
                "Vive en [el puerto](<../ubicaciones/Puerto Gris.md>), la [**Chispa**]{.alias} y [Gris]{.alias}.",
            )

        val report = check(files)

        assertTrue(report.importable)
        assertEquals(emptyList(), report.warnings)
        assertEquals(emptyList(), report.errors)
    }

    // --- Errors ---

    @Test
    fun `a file that is not a zip, or is truncated, is one error`() {
        val notZip = assertFailsWith<PackageRejected> { import("notas".encodeToByteArray()) }.errors
        val zip = target.zip(sampleFiles())
        val truncated = assertFailsWith<PackageRejected> { import(zip.copyOf(zip.size / 2)) }.errors

        assertEquals(1, notZip.size)
        assertEquals(1, truncated.size)
        assertNothingCreated()
    }

    @Test
    fun `without Campaña dot md nothing is imported`() {
        val files = sampleFiles().also { it.remove("Campaña.md") }

        val errors = rejected(files)

        assertEquals(listOf("Campaña.md"), errors.map { it.path })
        assertNothingCreated()
    }

    @Test
    fun `a newer format version is the only error`() {
        val files =
            sampleFiles()
                .edit("Campaña.md", "formato: 2", "formato: 3")
                .edit("pnjs/Elira.md", "estado_narrativo: vivo", "estado_narrativo: perdida")

        val errors = rejected(files)

        assertEquals(
            listOf(PackageIssue("Campaña.md", 2, "Este fichero es de una versión más nueva de la aplicación")),
            errors,
        )
        assertNothingCreated()
    }

    @Test
    fun `invalid YAML is an error with its line`() {
        val files = sampleFiles().edit("pnjs/Elira.md", "tipo: pnj", "tipo: pnj: otro")

        val errors = rejected(files)

        assertEquals(1, errors.size)
        assertEquals("pnjs/Elira.md", errors.single().path)
        assertEquals(files.lineOf("pnjs/Elira.md", "tipo: pnj: otro"), errors.single().line)
    }

    @Test
    fun `a value that is not allowed names the allowed ones`() {
        val files = sampleFiles().edit("pnjs/Elira.md", "estado_narrativo: vivo", "estado_narrativo: perdida")

        val report = check(files)

        assertEquals(
            listOf(
                PackageIssue(
                    "pnjs/Elira.md",
                    files.lineOf("pnjs/Elira.md", "estado_narrativo: perdida"),
                    "«estado_narrativo» no admite «perdida». Valores: vivo, herido, desaparecido, muerto",
                ),
            ),
            report.errors,
        )
    }

    @Test
    fun `a missing required key, a wrong type and a wrong moment are errors`() {
        val files =
            sampleFiles()
                .edit("pnjs/Elira.md", "nombre: Elira\n", "")
                .edit("pnjs/Varo.md", "creado: 2026-01-10T10:00:00Z", "creado: ayer")
                .edit("pjs/Kael.md", "activo: true", "activo: quizá")

        val report = check(files)

        report.has("pnjs/Elira.md", message = "falta la clave «nombre»")
        report.has("pnjs/Varo.md", files.lineOf("pnjs/Varo.md", "creado: ayer"), "ISO 8601")
        report.has("pjs/Kael.md", files.lineOf("pjs/Kael.md", "activo: quizá"), "true o false")
        assertEquals(3, report.errors.size)
    }

    @Test
    fun `the type must match the folder and be known`() {
        val files =
            sampleFiles()
                .edit("pnjs/Elira.md", "tipo: pnj", "tipo: pj")
                .edit("pnjs/Varo.md", "tipo: pnj", "tipo: dragon")

        val report = check(files)

        report.has("pnjs/Elira.md", message = "«tipo» es «pj»")
        report.has("pnjs/Varo.md", message = "Valores: pj, pnj, ubicacion, organizacion, informacion, clase")
    }

    @Test
    fun `two files with the same id are an error`() {
        val files = sampleFiles()
        val id =
            files
                .getValue("pnjs/Elira.md")
                .decodeToString()
                .lines()
                .first { it.startsWith("id: ") }
        files.edit(
            "pnjs/Varo.md",
            files
                .getValue("pnjs/Varo.md")
                .decodeToString()
                .lines()
                .first { it.startsWith("id: ") },
            id,
        )

        val errors = rejected(files)

        assertEquals(1, errors.size)
        assertTrue(errors.single().path in listOf("pnjs/Elira.md", "pnjs/Varo.md"))
        assertTrue("repetido" in errors.single().message)
    }

    @Test
    fun `an id that is not a UUID is an error`() {
        val files = sampleFiles().edit("pnjs/Elira.md", "id: 0197a000-0000-7000-8000-000000000005", "id: uno")

        check(files).has("pnjs/Elira.md", message = "no es un UUID")
    }

    @Test
    fun `the owner's errors are listed with their file and line and a file with an error is not checked`() {
        val files =
            sampleFiles()
                .put("pnjs/Otra Elira.md", "---\ntipo: pnj\nnombre: Elira\ndistintivo: la herrera\n---\n")
        target.contributors[0].problems = { parts ->
            parts
                .filter { it.ref.type == EntityType.NPC }
                .groupBy { it.header.text("nombre") to it.header.text("distintivo") }
                .filterValues { it.size > 1 }
                .values
                .flatten()
                .map { PortableProblem(it.ref, "nombre", it.header["nombre"]?.line, "Ya hay un PNJ llamado «Elira»") }
        }

        val errors = rejected(files)

        assertEquals(setOf("pnjs/Elira.md", "pnjs/Otra Elira.md"), errors.map { it.path }.toSet())
        assertEquals(setOf(3, 4), errors.map { it.line }.toSet())
        assertNothingCreated()
    }

    @Test
    fun `a name that holds another entity's id is shown as written and not replaced again`() {
        val eliraId = "0197a000-0000-7000-8000-000000000005"
        val varoId = "0197a000-0000-7000-8000-000000000006"
        val files = sampleFiles().edit("pnjs/Elira.md", "nombre: Elira", "nombre: $varoId")
        target.contributors[0].problems = { parts ->
            parts
                .filter { it.header.text("nombre") == varoId }
                .map { PortableProblem(it.ref, "nombre", null, "Choca $eliraId con $varoId") }
        }

        val report = check(files)

        report.has("pnjs/Elira.md", message = "Choca $varoId con Varo")
    }

    @Test
    fun `an image that is not an image or is over 10 MiB is an error`() {
        val pdf = sampleFiles().also { it["imagenes/elira.png"] = "%PDF-1.4".encodeToByteArray() }
        val big = sampleFiles().also { it["imagenes/elira.png"] = FakeImages.PNG + ByteArray(10 * 1024 * 1024) }

        check(pdf).has("imagenes/elira.png", message = "PNG")
        check(big).has("imagenes/elira.png", message = "10 MB")
        assertTrue(check(big).errors.size == 1)
    }

    @Test
    fun `an entry that leaves the package is an error`() {
        for (path in listOf("../fuera.md", "/absoluta/fuera.md", "pnjs/../../fuera.md")) {
            val files = sampleFiles().put(path, "fuera")

            val errors = rejected(files)

            assertEquals(listOf(path), errors.map { it.path })
            assertNothingCreated()
        }
    }

    @Test
    fun `every error is listed, not only the first`() {
        val files =
            sampleFiles()
                .edit("pnjs/Elira.md", "estado_narrativo: vivo", "estado_narrativo: perdida")
                .edit("ubicaciones/Puerto Gris.md", "tipo: ubicacion", "tipo: ubicacion: otra")
                .also { it["imagenes/elira.png"] = "%PDF".encodeToByteArray() }
                .put("../fuera.md", "fuera")

        val errors = rejected(files)

        assertEquals(
            setOf(
                "pnjs/Elira.md",
                "ubicaciones/Puerto Gris.md",
                "imagenes/elira.png",
                "../fuera.md",
            ),
            errors
                .map {
                    it.path
                }.toSet(),
        )
        assertEquals(4, errors.size)
        assertNothingCreated()
    }

    @Test
    fun `a failure while writing discards the new campaign and rethrows`() {
        target.contributors[1].onImport = { error("disco lleno") }
        val bytes = source.exportBytesAfterLoading()

        val failure = assertFailsWith<IllegalStateException> { import(bytes) }

        assertEquals("disco lleno", failure.message)
        assertEquals(
            listOf("prepare La Costa Rota | Una costa de naufragios y gremios.", "discard"),
            target.newCampaigns.events,
        )
        assertTrue(target.leftovers().isEmpty())
    }

    // --- What is written by hand ---

    @Test
    fun `a text edited by hand is applied`() {
        val files =
            sampleFiles()
                .edit("pnjs/Elira.md", "Quiere reabrir la forja.", "Quiere cerrar la forja para siempre.")
                .edit("pnjs/Elira.md", "roles: [herrera]", "roles: [herrera, mentora]")
                .edit("pjs/Kael.md", "jugador: Marta", "jugador: Pedro")

        import(files)

        val elira =
            target.contributors[0]
                .imports
                .flatten()
                .first { it.header.text("nombre") == "Elira" }
        assertEquals(
            "Quiere cerrar la forja para siempre.",
            elira.texts.first { it.heading == "Motivaciones" }.markdown,
        )
        assertEquals(
            listOf("herrera", "mentora"),
            (elira.header["roles"] as PortableValue.Items).values.map {
                (it as PortableValue.Text).value
            },
        )
        assertEquals(
            "Pedro",
            target.contributors[0]
                .imports
                .flatten()
                .first {
                    it.header.text("nombre") == "Kael"
                }.header
                .text("jugador"),
        )
    }

    @Test
    fun `a file without id becomes a new entity and a missing file is an absent entity`() {
        val files =
            sampleFiles()
                .put("pnjs/Nuevo.md", "---\ntipo: pnj\nnombre: Nuevo\n---\n")
                .also { it.remove("pnjs/Varo.md") }

        val imported = import(files)

        val names =
            target.contributors[0]
                .imports
                .flatten()
                .mapNotNull { it.header.text("nombre") }
        assertTrue("Nuevo" in names && "Varo" !in names)
        val nuevo =
            target.contributors[0]
                .imports
                .flatten()
                .first { it.header.text("nombre") == "Nuevo" }
        assertEquals(
            7,
            nuevo.ref.id
                .toString()[14]
                .digitToInt(),
        )
        assertTrue(imported.warnings.any { it.path == "pnjs/Elira.md" && "pnjs/Varo.md" in it.message })
    }

    @Test
    fun `references by root path, relative path or id all resolve`() {
        val files =
            Files()
                .apply {
                    put(
                        "Campaña.md",
                        "---\nformato: 1\nalcance: completa\nnombre: Mundo escrito a mano\n---\n",
                    )
                    put(
                        "ubicaciones/Puerto Gris.md",
                        "---\nid: 0197a000-0000-7000-8000-000000000001\ntipo: ubicacion\nnombre: Puerto Gris\n---\n",
                    )
                    put(
                        "ubicaciones/Faro Viejo.md",
                        "---\ntipo: ubicacion\nnombre: Faro Viejo\ndentro_de: 0197a000-0000-7000-8000-000000000001\n---\n",
                    )
                    put(
                        "pnjs/Elira.md",
                        "---\ntipo: pnj\nnombre: Elira\nfrecuenta: [ubicaciones/Puerto Gris.md]\n---\n",
                    )
                    put(
                        "pnjs/Varo.md",
                        "---\ntipo: pnj\nnombre: Varo\nfrecuenta: [../ubicaciones/Puerto Gris.md]\n---\n",
                    )
                    put(
                        "pnjs/Kora.md",
                        "---\ntipo: pnj\nnombre: Kora\nfrecuenta: [0197a000-0000-7000-8000-000000000001]\n---\n",
                    )
                }.mapValues { it.value }
                .let { Files(it) }

        val imported = import(files)

        assertEquals("Mundo escrito a mano", imported.name)
        assertEquals(emptyList(), imported.warnings)
        val port = Uuid.parse("0197a000-0000-7000-8000-000000000001")
        val links =
            target.contributors[1]
                .imports
                .flatten()
                .filter { it.ref.type == EntityType.NPC }
        assertEquals(3, links.size)
        for (part in links) {
            val ref = (part.header["frecuenta"] as PortableValue.Items).values.single() as PortableValue.Reference
            assertEquals(port, ref.ref.id)
        }
        val faro =
            target.contributors[0]
                .imports
                .flatten()
                .first { it.header.text("nombre") == "Faro Viejo" }
        assertEquals(port, (faro.header["dentro_de"] as PortableValue.Reference).ref.id)
    }

    private fun Files(map: Map<String, String>): Files =
        Files().also { files ->
            map.forEach { (k, v) ->
                files[k] =
                    v.encodeToByteArray()
            }
        }

    @Test
    fun `a link to another file of the package is a mention and other links stay`() {
        val files =
            sampleFiles().edit(
                "pnjs/Elira.md",
                "Vive en [Puerto Gris](<../ubicaciones/Puerto Gris.md>).",
                "Vive en [el puerto](../ubicaciones/Puerto Gris.md), odia [la web](https://example.com) y a [Varo](entity:0197a000-0000-7000-8000-000000000006).",
            )

        import(files)

        val description =
            target.contributors[0].imports.flatten().first { it.header.text("nombre") == "Elira" }.texts.first {
                it.heading ==
                    "Descripción"
            }
        // The link text "el puerto" is not the name: the mention shows its own text (spec 017 FR-017).
        val puerto =
            StoredMentions.render("el puerto", Uuid.parse("0197a000-0000-7000-8000-000000000002"), ownText = true)
        val varo = StoredMentions.render("Varo", Uuid.parse("0197a000-0000-7000-8000-000000000006"))
        assertEquals("Vive en $puerto, odia [la web](https://example.com) y a $varo.", description.markdown)
    }

    // --- Warnings ---

    @Test
    fun `an absent reference, an unknown key, a stray file and a partial scope are warnings`() {
        val files =
            sampleFiles()
                .put(
                    "pnjs/Varo el Joven.md",
                    "---\ntipo: pnj\nnombre: Varo el Joven\nretrato: imagenes/nada.png\nclases: [clases/Nada.md]\n---\n",
                ).edit("pnjs/Elira.md", "tipo: pnj", "tipo: pnj\napodo: la Chispa")
                .edit("Campaña.md", "alcance: completa", "alcance: parcial")
                .put("notas/ideas.md", "Ideas")
                .put("pnjs/lista.txt", "Una lista")
                .put("LEEME.md", "Hola")
                .put("FORMATO.md", "otro")

        val report = check(files)

        assertTrue(report.importable)
        report.has("pnjs/Varo el Joven.md", 4, "imagenes/nada.png", report.warnings)
        report.has("pnjs/Varo el Joven.md", 5, "clases/Nada.md", report.warnings)
        report.has("pnjs/Elira.md", files.lineOf("pnjs/Elira.md", "apodo: la Chispa"), "apodo", report.warnings)
        report.has("Campaña.md", files.lineOf("Campaña.md", "alcance: parcial"), "parcial", report.warnings)
        assertEquals(
            setOf(
                "pnjs/Varo el Joven.md",
                "pnjs/Elira.md",
                "Campaña.md",
                "notas/ideas.md",
                "pnjs/lista.txt",
                "LEEME.md",
            ),
            report.warnings.map { it.path }.toSet(),
        )
    }

    @Test
    fun `a mention of something absent stays as plain text with a warning on its line`() {
        val files =
            sampleFiles().edit(
                "pnjs/Elira.md",
                "Vive en",
                "Vive cerca de @[Faro Perdido](entity:0197a000-0000-7000-8000-0000000000ff) y en",
            )

        val imported = import(files)

        val line = files.lineOf("pnjs/Elira.md", "Vive cerca de")
        assertTrue(
            imported.warnings.any { it.path == "pnjs/Elira.md" && it.line == line && "Faro Perdido" in it.message },
        )
        val description =
            target.contributors[0].imports.flatten().first { it.header.text("nombre") == "Elira" }.texts.first {
                it.heading ==
                    "Descripción"
            }
        assertTrue(description.markdown.startsWith("Vive cerca de Faro Perdido y en @[Puerto Gris]"))
    }

    @Test
    fun `two images with the same bytes are imported once and a portrait of either uses it`() {
        val files =
            Files().apply {
                put(
                    "Campaña.md",
                    (
                        "---\nformato: 1\nalcance: completa\nnombre: Dos imágenes\nimagenes:\n" +
                            "  - id: 0197a000-0000-7000-8000-0000000000a1\n    nombre: a\n    fichero: imagenes/a.png\n" +
                            "  - id: 0197a000-0000-7000-8000-0000000000b1\n    nombre: b\n    fichero: imagenes/b.png\n---\n"
                    ).encodeToByteArray(),
                )
                put("imagenes/a.png", FakeImages.png(7))
                put("imagenes/b.png", FakeImages.png(7))
                put(
                    "pnjs/Elira.md",
                    "---\ntipo: pnj\nnombre: Elira\nretrato: imagenes/b.png\n---\n".encodeToByteArray(),
                )
            }

        val imported = import(files)

        assertEquals(1, target.images.stored.size)
        assertEquals(
            listOf(
                PackageIssue("imagenes/b.png", null, "imagenes/b.png es igual que imagenes/a.png; se importa una vez"),
            ),
            imported.warnings,
        )
        val portrait =
            target.contributors[0]
                .imports
                .flatten()
                .single()
                .header["retrato"] as PortableValue.Image
        assertEquals(Uuid.parse("0197a000-0000-7000-8000-0000000000a1"), portrait.id)
    }

    @Test
    fun `the generated links section and the portrait line are ignored without a warning`() {
        val bytes = sampleFiles()
        bytes["pnjs/Elira.md"] =
            (bytes.getValue("pnjs/Elira.md").decodeToString() + "- inventado: [Nada](nada.md)\n").encodeToByteArray()
        bytes.edit("pnjs/Elira.md", "![Retrato](../imagenes/elira.png)", "![Retrato](../imagenes/otra.png)")

        val imported = import(bytes)

        assertEquals(emptyList(), imported.warnings)
        val portrait =
            target.contributors[0]
                .imports
                .flatten()
                .first {
                    it.header.text(
                        "nombre",
                    ) == "Elira"
                }.header["retrato"]
        assertTrue(portrait is PortableValue.Image)
    }

    @Test
    fun `text before the first section is ignored with a warning, but not the portrait line`() {
        val files = sampleFiles().edit("pnjs/Varo.md", "## Descripción", "Un texto suelto.\n\n## Descripción")

        val report = check(files)

        assertEquals(1, report.warnings.size)
        report.has(
            "pnjs/Varo.md",
            files.lineOf("pnjs/Varo.md", "Un texto suelto."),
            "antes de la primera sección",
            report.warnings,
        )
    }

    @Test
    fun `a copy without a source file keeps its name and a copy heading with a missing file warns`() {
        val files =
            sampleFiles().edit(
                "organizaciones/Gremio de Mercaderes.md",
                "nombre: Gremio de Mercaderes",
                "nombre: Gremio de Mercaderes",
            )
        files.remove("organizaciones/Gremio de Mercaderes.md")

        val report = check(files)

        assertTrue(report.importable)
        assertTrue(report.warnings.any { it.path == "pjs/Kael.md" && "Gremio de Mercaderes.md" in it.message })
    }
}
