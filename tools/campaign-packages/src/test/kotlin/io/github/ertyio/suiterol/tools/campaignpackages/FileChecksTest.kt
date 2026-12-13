// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Proves with tiny packages that each check of [FileChecks] can fail and can pass. */
class FileChecksTest {
    private fun npc(
        name: String,
        extra: String = "",
        body: String = "Texto.",
    ) = "---\ntipo: pnj\nnombre: $name\n$extra---\n\n## Descripción\n\n$body\n"

    private fun content(vararg files: Pair<String, String>) =
        PackageContent(mapOf(CAMPAIGN_FILE to "---\nformato: 2\nnombre: Prueba\n---\n") + files)

    @Test
    fun `a header with an id, a UUID or a date is reported by file`() {
        val withId = content("pnjs/A.md" to npc("A", "id: 0197a000-0000-7000-8000-000000000001\n"))
        assertEquals(listOf("pnjs/A.md: contains a UUID", "pnjs/A.md: has an 'id' key"), FileChecks.noIds(withId))
        val withDate = content("pnjs/B.md" to npc("B", "creado: 2026-01-01T10:00:00Z\n"))
        assertTrue(FileChecks.noIds(withDate).any { it.startsWith("pnjs/B.md: has the date key 'creado'") })
        val copy = "sabe:\n  - origen: pnjs/B.md\n    nombre_origen: B\n    copiado: 2026-01-01T10:00:00Z\n"
        assertEquals(emptyList(), FileChecks.noIds(content("pnjs/C.md" to npc("C", copy))))
    }

    @Test
    fun `a reference or a link that points nowhere is reported, a relative one resolves`() {
        val broken =
            content("pnjs/A.md" to npc("A", "frecuenta: [ubicaciones/Nada.md]\n", "Ve a [Nadie](../pnjs/Nadie.md)."))
        assertEquals(2, FileChecks.unresolvedLinks(broken).size)
        val fine =
            content(
                "pnjs/A.md" to
                    npc("A", "miembro_de: [pnjs/B.md]\n", "Conoce a [B](B.md) y a [la otra](<../pnjs/B.md>)."),
                "pnjs/B.md" to npc("B"),
            )
        assertEquals(emptyList(), FileChecks.unresolvedLinks(fine))
    }

    @Test
    fun `a link in the motivations of an NPC is reported`() {
        val files =
            content(
                "pnjs/A.md" to npc("A", body = "Conoce a [B](B.md).\n\n## Motivaciones\n\nHuir de [B](B.md)."),
                "pnjs/B.md" to npc("B", body = "Ve a [A](A.md).\n\n## Motivaciones\n\nQue A vuelva."),
            )
        assertEquals(
            listOf("pnjs/A.md: '## Motivaciones' takes no mentions, and it has '[B]'"),
            FileChecks.linksInPlainSections(files),
        )
    }

    @Test
    fun `an entity with no link, relation or mention is isolated, in either direction`() {
        val three =
            content(
                "pnjs/A.md" to npc("A", "miembro_de: [pnjs/B.md]\n"),
                "pnjs/B.md" to npc("B"),
                "pnjs/C.md" to npc("C", body = "Nadie la nombra."),
            )
        assertEquals(listOf("pnjs/C.md: no link, relation or mention"), FileChecks.isolatedEntities(three))
    }

    @Test
    fun `the generated links section does not connect an entity`() {
        val files =
            content(
                "pnjs/A.md" to
                    npc("A", body = "Solo.\n\n## Vínculos (generado: se ignora al importar)\n\n- menciona: [B](B.md)"),
                "pnjs/B.md" to npc("B"),
            )
        assertEquals(2, FileChecks.isolatedEntities(files).size)
    }

    @Test
    fun `names out of NFC and files that differ only in case are reported`() {
        val decomposed = "María"
        val files =
            content(
                "pnjs/$decomposed.md" to npc(decomposed),
                "pnjs/maría.md" to npc("maría"),
                "pnjs/MARÍA.md" to npc("MARÍA"),
            )
        val problems = FileChecks.namesAndFiles(files)
        assertTrue(problems.any { it.contains("not in NFC") }, problems.toString())
        assertTrue(problems.any { it.startsWith("files that differ only in case") }, problems.toString())
    }

    @Test
    fun `a file name must be the name, or the name and the distintivo`() {
        val files =
            content(
                "pnjs/Maren (herrera).md" to npc("Maren", "distintivo: herrera\n"),
                "pnjs/Maren.md" to npc("Maren", "distintivo: barquera\n"),
                "pnjs/Otro.md" to npc("Distinto"),
            )
        assertEquals(
            listOf(
                "pnjs/Maren.md: the file should be called 'Maren (barquera).md'",
                "pnjs/Otro.md: the file should be called 'Distinto.md'",
            ),
            FileChecks.fileNames(files),
        )
    }

    @Test
    fun `an information without title is called like the first words of its text`() {
        val header = "---\ntipo: informacion\n---\n\n"
        val link = "[Torvane](../ubicaciones/Torvane.md)"
        val text = "Un carro de sal paga tres veces antes de llegar a $link desde Cuvarín.\n"
        val good = "informacion/Un carro de sal paga tres veces antes de llegar a Torvane.md"
        assertEquals(emptyList(), FileChecks.fileNames(content(good to header + text)))
        assertEquals(1, FileChecks.fileNames(content("informacion/Otro.md" to header + text)).size)
    }

    @Test
    fun `counts, folders and types are checked`() {
        val files = content("pnjs/A.md" to npc("A"), "notas.txt" to "x", "pjs/B.md" to npc("B"))
        val problems = FileChecks.structureAndCounts(files, mapOf(PackageFolder.PNJS to 2))
        assertTrue(problems.contains("notas.txt: not in the structure of a package"), problems.toString())
        assertTrue(problems.any { it.startsWith("pjs/B.md: tipo is 'pnj'") }, problems.toString())
        assertTrue(problems.contains("pnjs/: 1 files, expected 2"), problems.toString())
    }

    @Test
    fun `roles are counted per NPC and the gods are exactly six`() {
        val npcs = (1..5).associate { "pnjs/N$it.md" to npc("N$it", "roles: [divinidad, herrero]\n") }
        val problems = FileChecks.roles(PackageContent(npcs))
        assertTrue(problems.contains("pnjs/: 5 NPCs with the role 'divinidad', expected 6"), problems.toString())
        assertTrue(problems.any { it.contains("0 common roles") }, problems.toString())
        assertTrue(problems.any { it.contains("0 roles used once") }, problems.toString())
    }
}
