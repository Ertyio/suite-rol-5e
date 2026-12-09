// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A contributor that owns nothing, for the describers of the tests. */
internal object NoPorting : PortableContributor {
    override fun keys(type: EntityType): List<PortableKey> = emptyList()

    override fun sections(type: EntityType): List<PortableSection> = emptyList()

    override fun export(): List<PortablePart> = emptyList()

    override fun check(
        parts: List<PortablePart>,
        packageRefs: Set<EntityRef>,
    ): List<PortableProblem> = emptyList()

    override fun import(
        parts: List<PortablePart>,
        now: Instant,
    ) = Unit

    override fun nameOf(part: PortablePart): String? = null
}

class PortableTest {
    private val ref = EntityRef(EntityType.NPC, Uuid.generateV7())
    private val moment = Instant.parse("2026-12-08T10:00:00Z")

    @Test
    fun `the header leaves out what the format does not write`() {
        val header =
            portableHeader {
                text("nombre", "Elira")
                text("distintivo", null)
                text("vacio", "")
                flag("rumor", false)
                flag("activo", false, always = true)
                textList("roles", emptyList())
                items("conoce", emptyList())
                reference("dentro_de", null)
                image("retrato", null)
                moment("creado", null)
            }
        assertEquals(listOf("nombre", "activo"), header.keys.toList())
        assertEquals(false, header.flag("activo"))
    }

    @Test
    fun `the header keeps the order in which keys were added`() {
        val header =
            portableHeader {
                text("b", "2")
                text("a", "1")
                moment("c", moment)
            }
        assertEquals(listOf("b", "a", "c"), header.keys.toList())
        assertEquals(moment, header.moment("c"))
    }

    @Test
    fun `values are read by their kind and a different kind reads as absent`() {
        val image = Uuid.generateV7()
        val header =
            portableHeader {
                text("nombre", "Elira")
                flag("activo", true)
                reference("dentro_de", ref)
                image("retrato", image)
                textList("roles", listOf("herrera", "espía"))
                items(
                    "conoce",
                    listOf(
                        PortableValue.Reference(ref),
                        PortableValue.Entry(
                            mapOf("destino" to PortableValue.Reference(ref)),
                        ),
                    ),
                )
            }
        assertEquals("Elira", header.text("nombre"))
        assertEquals(true, header.flag("activo"))
        assertEquals(ref, header.reference("dentro_de"))
        assertEquals(image, header.image("retrato"))
        assertEquals(listOf("herrera", "espía"), header.textList("roles"))
        assertEquals(1, header.entries("conoce").size)
        assertNull(header.text("activo"))
        assertNull(header.flag("nombre"))
        assertTrue(header.items("nada").isEmpty())
    }

    @Test
    fun `the body of a part is found by its heading`() {
        val part =
            PortablePart(
                ref,
                emptyMap(),
                listOf(PortableText("Descripción", "Una herrera"), PortableText(null, "Texto")),
            )
        assertEquals("Una herrera", part.body("Descripción"))
        assertEquals("Texto", part.body(null))
        assertNull(part.body("Secreto (solo DM)"))
    }

    @Test
    fun `a contributor that owns nothing exports nothing`() {
        assertTrue(NoPorting.export().isEmpty())
        assertTrue(NoPorting.keys(EntityType.PC).isEmpty())
    }
}
