// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Proves that the FR-015 check of the generator tests ([missingCoverage]) can be satisfied, by a small package written
 * by hand, and that it names what is missing, so the generator tests fail for the right reason.
 */
class GeneratedCoverageTest {
    private val id = { n: Int -> "0197a000-0000-7000-8000-%012d".format(n) }

    private fun package0(): Map<String, String> =
        sortedMapOf("Campaña.md" to CAMPAIGN, kael(), elira(), *others().toTypedArray())

    private fun kael() =
        "pjs/Kael.md" to
            """
            ---
            id: ${id(1)}
            tipo: pj
            nombre: Kael
            conoce:
              - destino: ubicaciones/Puerto.md
                destacada_por: [pjs/Kael.md]
            miembro_de: [organizaciones/Gremio.md]
            clases: [clases/Herrero.md]
            tiene:
              - destino: objetos/Lingote.md
                cantidad: 2.50
                unidad: kg
            sabe:
              - origen: organizaciones/Gremio.md
                nombre_origen: Gremio
                copiado: 2026-01-20T21:15:00Z
              - origen: clases/Herrero.md
                nombre_origen: Herrero
                copiado: 2026-01-20T21:15:00Z
            ---

            ## Lo que sabe

            ### [Gremio](<../organizaciones/Gremio.md>)

            Texto viejo.

            ### [Herrero](../clases/Herrero.md)

            Conocen el hierro.
            """.trimIndent() + "\n"

    private fun elira() =
        "pnjs/Elira.md" to
            """
            ---
            id: ${id(2)}
            tipo: pnj
            nombre: Elira
            frecuenta: [ubicaciones/Puerto.md]
            miembro_de: [organizaciones/Gremio.md]
            clases: [clases/Herrero.md]
            tiene: [objetos/Lingote.md]
            actitudes:
              - pj: pjs/Kael.md
                actitud: neutral
            relaciones:
              - destino: pnjs/Elira.md
                etiqueta: conoce a
                etiqueta_inversa: es conocida por
                categorias: [amistad]
                vigencia: vigente
                descripcion: Desde niñas.
              - destino: pnjs/Elira.md
                etiqueta: fue rival de
                vigencia: pasada
                borrador: true
              - destino: pnjs/Elira.md
                etiqueta: será rival de
                vigencia: futura
                destacada: true
                destacada_por: [pjs/Kael.md]
            ---

            ## Descripción

            Habla con [Gremio](../organizaciones/Gremio.md) y con [los mercaderes](../organizaciones/Gremio.md);
            la llaman [la Herrera]{.alias}.

            ## Secreto (solo DM)

            Debe dinero.
            """.trimIndent() + "\n"

    private fun others() =
        listOf(
            "ubicaciones/Puerto.md" to "---\nid: ${id(3)}\ntipo: ubicacion\nnombre: Puerto\n---\n",
            "ubicaciones/Faro.md" to
                "---\nid: ${id(4)}\ntipo: ubicacion\nnombre: Faro\ndentro_de: ubicaciones/Puerto.md\n---\n",
            "ubicaciones/Sala.md" to
                "---\nid: ${id(5)}\ntipo: ubicacion\nnombre: Sala\ndentro_de: ubicaciones/Faro.md\n---\n",
            "organizaciones/Gremio.md" to
                "---\nid: ${id(6)}\ntipo: organizacion\nnombre: Gremio\nopera_en: [ubicaciones/Puerto.md]\n---\n\n" +
                "## Conocimiento común\n\nTexto nuevo.\n",
            "informacion/Rumor.md" to RUMOUR,
            "clases/Herrero.md" to
                "---\nid: ${id(8)}\ntipo: clase\nnombre: Herrero\n---\n\n## Conocimiento común\n\nConocen el hierro.\n",
            "clases/Forjador.md" to
                "---\nid: ${id(9)}\ntipo: clase\nnombre: Forjador\nespecializacion_de: [clases/Herrero.md]\n---\n",
            "objetos/Lingote.md" to INGOT,
            "conceptos/Lengua.md" to "---\nid: ${id(11)}\ntipo: concepto\nnombre: Lengua\n---\n",
        )

    private companion object {
        const val CAMPAIGN = "---\nformato: 2\nnombre: Prueba\n---\n\n## Descripción\n\nTexto.\n"
        const val RUMOUR =
            "---\nid: 0197a000-0000-7000-8000-000000000007\ntipo: informacion\ntitulo: Rumor\n" +
                "borrador: true\nrumor: true\nsobre: [pnjs/Elira.md]\n---\n\nAlgo.\n"
        const val INGOT =
            "---\nid: 0197a000-0000-7000-8000-000000000010\ntipo: objeto\nnombre: Lingote\n" +
                "esta_en:\n  - destino: ubicaciones/Sala.md\n    cantidad: 120.5\n    unidad: kg\n---\n"
    }

    private fun replaced(
        path: String,
        old: String,
        new: String,
    ): Map<String, String> = package0().toSortedMap().also { it[path] = it.getValue(path).replace(old, new) }

    @Test
    fun `a package that holds every case misses nothing`() {
        assertEquals(emptyList(), missingCoverage(package0()))
    }

    @Test
    fun `what is missing is named`() {
        assertEquals(listOf("a rumour"), missingCoverage(replaced("informacion/Rumor.md", "rumor: true\n", "")))
        assertEquals(
            listOf("an outdated copy"),
            missingCoverage(replaced("pjs/Kael.md", "Texto viejo.", "Texto nuevo.")),
        )
        assertEquals(
            listOf("a free relation highlighted by a PC ('destacada_por')"),
            missingCoverage(replaced("pnjs/Elira.md", "    destacada_por: [pjs/Kael.md]\n", "")),
        )
        assertEquals(
            listOf("a mention that follows the name of its entity"),
            missingCoverage(replaced("pnjs/Elira.md", "[Gremio](../organizaciones/Gremio.md)", "el gremio")),
            "the headings of the copies are not mentions",
        )
        val noClasses = package0() - "clases/Forjador.md"
        assertTrue(missingCoverage(noClasses).contains("a typed link 'especializacion_de' in clases/"))
    }

    @Test
    fun `an id that is not a UUID version 7 is named`() {
        val wrong = replaced("conceptos/Lengua.md", "-7000-", "-4000-")
        assertEquals(listOf("an id (UUID version 7) in every entity"), missingCoverage(wrong))
    }

    @Test
    fun `repeated names are found, and a distintivo tells them apart`() {
        val files =
            mapOf(
                "pnjs/Maren (herrera).md" to "---\ntipo: pnj\nnombre: Maren\ndistintivo: herrera\n---\n",
                "pnjs/Maren (barquera).md" to "---\ntipo: pnj\nnombre: Maren\ndistintivo: barquera\n---\n",
            )
        assertEquals(emptyList(), repeatedNames(files))
        assertEquals(2, namesWithDistintivo(files))
        val twins = files + ("pnjs/Maren (2).md" to "---\ntipo: pnj\nnombre: Maren\ndistintivo: herrera\n---\n")
        assertEquals(1, repeatedNames(twins).size)
    }
}
