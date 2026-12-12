// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.entries
import io.github.ertyio.suiterol.features.links.application.LinksPorting
import io.github.ertyio.suiterol.features.links.domain.Link
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Spec 016 FR-021 to FR-023: `tiene` and `esta_en` in the portable format. */
class HoldingPortingTest {
    private val links = FakeLinks()
    private val porting = LinksPorting(links, FakeFreeRelations(links))
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val elira = EntityRef(EntityType.NPC, Uuid.generateV7())
    private val kael = EntityRef(EntityType.PC, Uuid.generateV7())
    private val needle = EntityRef(EntityType.ITEM, Uuid.generateV7())
    private val ingots = EntityRef(EntityType.ITEM, Uuid.generateV7())
    private val port = EntityRef(EntityType.LOCATION, Uuid.generateV7())
    private val guild = EntityRef(EntityType.ORGANIZATION, Uuid.generateV7())

    @Suppress("LongParameterList")
    private fun stored(
        kind: LinkKind,
        from: EntityRef,
        to: EntityRef,
        n: Long,
        quantity: String? = null,
        unit: String? = null,
    ) = Link(
        Uuid.generateV7(),
        kind,
        from,
        to,
        Instant.fromEpochMilliseconds(1_700_000_000_000 + n),
        quantity = quantity,
        unit = unit,
    ).also(links::insertIfAbsent)

    private fun entry(
        line: Int,
        target: EntityRef,
        vararg fields: Pair<String, String>,
    ) = PortableValue.Entry(
        mapOf("destino" to PortableValue.Reference(target, line)) +
            fields.associate { it.first to PortableValue.Text(it.second) },
        line,
    )

    private fun part(
        ref: EntityRef,
        key: String,
        vararg entries: PortableValue,
    ) = PortablePart(ref, mapOf(key to PortableValue.Items(entries.toList())))

    @Test
    fun `tiene and esta_en are written in the file of the holder and of the object with every digit`() {
        stored(LinkKind.HOLDS, elira, ingots, 1, "2.50", "kg")
        stored(LinkKind.HOLDS, elira, needle, 2, unit = "un saco")
        stored(LinkKind.HOLDS, kael, needle, 3)
        stored(LinkKind.LOCATED_IN, ingots, port, 4, "123456789012.5", "kg")
        stored(LinkKind.LOCATED_IN, needle, port, 5, "0.000001")
        val parts = porting.export().associateBy { it.ref }
        val held = parts.getValue(elira).header.entries("tiene")
        assertEquals(listOf("id", "destino", "cantidad", "unidad"), held[0].fields.keys.toList())
        assertEquals(PortableValue.Text("2.50"), held[0].fields["cantidad"])
        assertEquals(listOf("id", "destino", "unidad"), held[1].fields.keys.toList())
        assertEquals(
            listOf("id", "destino"),
            parts
                .getValue(kael)
                .header
                .entries("tiene")
                .single()
                .fields.keys
                .toList(),
        )
        val placed =
            parts
                .getValue(ingots)
                .header
                .entries("esta_en")
                .single()
                .fields
        assertEquals(PortableValue.Text("123456789012.5"), placed["cantidad"])
        assertEquals(
            PortableValue.Text("0.000001"),
            parts
                .getValue(needle)
                .header
                .entries("esta_en")
                .single()
                .fields["cantidad"],
        )
        assertNull(parts[port])
    }

    @Test
    fun `import recreates the links with their quantity and unit exactly as written, in order`() {
        val exported =
            listOf(
                part(elira, "tiene", entry(4, ingots, "cantidad" to "0.000001", "unidad" to " kg "), entry(5, needle)),
                part(ingots, "esta_en", entry(4, port, "cantidad" to "123456789012.5", "unidad" to "kg")),
            )
        assertEquals(emptyList(), porting.check(exported, emptySet()))
        porting.import(exported, now)
        val rows = links.rows
        assertEquals(listOf(ingots.id, needle.id), rows.filter { it.kind == LinkKind.HOLDS }.map { it.target.id })
        assertEquals("0.000001" to "kg", rows.first { it.kind == LinkKind.HOLDS }.let { it.quantity to it.unit })
        assertEquals("123456789012.5", rows.single { it.kind == LinkKind.LOCATED_IN }.quantity)
        assertNull(rows.last { it.kind == LinkKind.HOLDS }.quantity)
    }

    @Test
    fun `an invalid quantity, a long unit, a wrong end or a repeated pair are errors with the exact messages`() {
        fun messages(vararg values: PortableValue) =
            porting.check(listOf(part(elira, "tiene", *values)), emptySet()).map { it.message }
        listOf("0", "-1", "dos", "1234567890123", "0.1234567").forEach {
            assertEquals(
                listOf("«cantidad» no es una cantidad válida: $it"),
                messages(entry(4, needle, "cantidad" to it)),
            )
        }
        assertEquals(
            listOf("«unidad» supera los 20 caracteres"),
            porting
                .check(
                    listOf(part(needle, "esta_en", entry(4, port, "unidad" to "u".repeat(21)))),
                    emptySet(),
                ).map { it.message },
        )
        assertEquals(listOf("«tiene» debe apuntar a un objeto"), messages(entry(4, port)))
        assertEquals(
            listOf("«esta_en» debe apuntar a una ubicación"),
            porting.check(listOf(part(needle, "esta_en", entry(4, elira))), emptySet()).map { it.message },
        )
        assertEquals(
            listOf("«tiene» repite el vínculo con {ruta:${needle.id}}"),
            messages(entry(4, needle, "cantidad" to "1"), entry(5, needle, "cantidad" to "2")),
        )
    }

    @Test
    fun `tiene and esta_en are never declared for other types and have no highlights`() {
        assertEquals(emptyList(), porting.keys(EntityType.ORGANIZATION).filter { it.name == "tiene" })
        assertEquals(emptyList(), porting.keys(EntityType.LOCATION).filter { it.name == "esta_en" })
        val tiene = porting.keys(EntityType.PC).first { it.name == "tiene" }
        assertEquals("tiene", tiene.reading?.fromSource)
        assertEquals("en manos de", tiene.reading?.fromTarget)
        assertEquals(listOf("id", "destino", "cantidad", "unidad"), tiene.entry.map { it.name })
        val estaEn = porting.keys(EntityType.ITEM).first { it.name == "esta_en" }
        assertEquals("está en", estaEn.reading?.fromSource)
        assertEquals("alberga", estaEn.reading?.fromTarget)
        assertEquals(guild.type, EntityType.ORGANIZATION)
    }
}
