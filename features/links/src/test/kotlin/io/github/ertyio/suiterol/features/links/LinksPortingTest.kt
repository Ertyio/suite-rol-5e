// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.core.entitygraph.entries
import io.github.ertyio.suiterol.core.entitygraph.items
import io.github.ertyio.suiterol.features.links.application.LinksPorting
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.Link
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlin.uuid.Uuid

class LinksPortingTest {
    private val links = FakeLinks()
    private val relations = FakeFreeRelations(links)
    private val porting = LinksPorting(links, relations)
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val at = { n: Long -> Instant.fromEpochMilliseconds(1_700_000_000_000 + n) }

    private val elira = EntityRef(EntityType.NPC, Uuid.generateV7())
    private val borin = EntityRef(EntityType.NPC, Uuid.generateV7())
    private val lyra = EntityRef(EntityType.PC, Uuid.generateV7())
    private val tarn = EntityRef(EntityType.PC, Uuid.generateV7())
    private val port = EntityRef(EntityType.LOCATION, Uuid.generateV7())
    private val bay = EntityRef(EntityType.LOCATION, Uuid.generateV7())
    private val guild = EntityRef(EntityType.ORGANIZATION, Uuid.generateV7())
    private val smith = EntityRef(EntityType.CHARACTER_CLASS, Uuid.generateV7())
    private val rumor = EntityRef(EntityType.INFORMATION, Uuid.generateV7())

    private fun link(
        kind: LinkKind,
        from: EntityRef,
        to: EntityRef,
        n: Long,
    ) = Link(Uuid.generateV7(), kind, from, to, at(n)).also(links::insertIfAbsent)

    private fun attitude(
        from: EntityRef,
        to: EntityRef,
        n: Long,
        value: String,
        note: String? = null,
    ) = Link(Uuid.generateV7(), LinkKind.ATTITUDE_TOWARDS, from, to, at(n), value, note).also(links::insertIfAbsent)

    private fun relation(
        from: EntityRef,
        to: EntityRef,
        label: String,
        n: Long,
    ) = FreeRelation(
        Uuid.generateV7(),
        from,
        to,
        label,
        null,
        emptyList(),
        RelationValidity.UNSPECIFIED,
        draft = false,
        description = null,
        highlighted = false,
        createdAt = at(n),
        updatedAt = at(n),
    ).also(relations::insert)

    private fun reference(
        ref: EntityRef,
        line: Int? = null,
    ) = PortableValue.Reference(ref, line)

    private fun text(value: String) = PortableValue.Text(value)

    private fun list(vararg values: PortableValue) = PortableValue.Items(values.toList())

    private fun holders(vararg refs: EntityRef) = list(*refs.map { reference(it) }.toTypedArray())

    private fun entry(
        line: Int?,
        vararg fields: Pair<String, PortableValue>,
    ) = PortableValue.Entry(mapOf(*fields), line)

    private fun partOf(
        ref: EntityRef,
        key: String,
        vararg values: PortableValue,
    ) = PortablePart(ref, mapOf(key to list(*values)))

    @Test
    fun `declares the link keys of each type in file order`() {
        fun names(type: EntityType) = porting.keys(type).map { it.name }
        assertEquals(listOf("conoce", "miembro_de", "clases", "relaciones"), names(EntityType.PC))
        assertEquals(listOf("frecuenta", "miembro_de", "clases", "actitudes", "relaciones"), names(EntityType.NPC))
        assertEquals(listOf("relaciones"), names(EntityType.LOCATION))
        assertEquals(listOf("opera_en", "relaciones"), names(EntityType.ORGANIZATION))
        assertEquals(listOf("sobre", "relaciones"), names(EntityType.INFORMATION))
        assertEquals(listOf("relaciones"), names(EntityType.CHARACTER_CLASS))
        assertTrue(porting.sections(EntityType.NPC).isEmpty())
    }

    @Test
    fun `declares readings, targets and the fields of an entry`() {
        val frecuenta = porting.keys(EntityType.NPC).first { it.name == "frecuenta" }
        assertEquals(PortableKind.REFERENCE_LIST, frecuenta.kind)
        assertEquals("frecuenta", frecuenta.reading?.fromSource)
        assertEquals("la frecuentan", frecuenta.reading?.fromTarget)
        val sobre = porting.keys(EntityType.INFORMATION).first { it.name == "sobre" }
        assertEquals(setOf(EntityType.PC, EntityType.NPC, EntityType.LOCATION, EntityType.ORGANIZATION), sobre.targets)
        val relaciones = porting.keys(EntityType.NPC).last()
        assertEquals(
            listOf(
                "destino",
                "etiqueta",
                "etiqueta_inversa",
                "categorias",
                "vigencia",
                "borrador",
                "destacada",
                "descripcion",
                "destacada_por",
                "creado",
                "modificado",
            ),
            relaciones.entry.map { it.name },
        )
    }

    @Test
    fun `each link is written once in the header of its source, in creation order`() {
        link(LinkKind.FREQUENTS, elira, bay, n = 2)
        link(LinkKind.FREQUENTS, elira, port, n = 1)
        link(LinkKind.MEMBER_OF, elira, guild, n = 3)
        link(LinkKind.HAS_CLASS, elira, smith, n = 4)
        link(LinkKind.FREQUENTS, lyra, port, n = 5)
        link(LinkKind.OPERATES_IN, guild, port, n = 6)
        link(LinkKind.ABOUT, rumor, lyra, n = 7)
        val parts = porting.export().associateBy { it.ref }
        assertEquals(listOf(reference(port), reference(bay)), parts.getValue(elira).header.items("frecuenta"))
        assertEquals(listOf(reference(guild)), parts.getValue(elira).header.items("miembro_de"))
        assertEquals(listOf(reference(smith)), parts.getValue(elira).header.items("clases"))
        assertEquals(listOf(reference(port)), parts.getValue(lyra).header.items("conoce"))
        assertEquals(listOf(reference(port)), parts.getValue(guild).header.items("opera_en"))
        assertEquals(listOf(reference(lyra)), parts.getValue(rumor).header.items("sobre"))
        assertNull(parts[port])
        assertNull(parts.getValue(lyra).header["frecuenta"])
    }

    @Test
    fun `attitudes keep their value, note and highlights`() {
        val distrust = attitude(elira, lyra, 1, "DISTRUSTS", "No se fía")
        attitude(elira, tarn, 2, "HOSTILE")
        links.addHighlight(distrust.id, lyra.id, at(9))
        val entries =
            porting
                .export()
                .single { it.ref == elira }
                .header
                .entries("actitudes")
        assertEquals(2, entries.size)
        val first = entries.first().fields
        assertEquals(reference(lyra), first["pj"])
        assertEquals(text("desconfía"), first["actitud"])
        assertEquals(text("No se fía"), first["nota"])
        assertEquals(holders(lyra), first["destacada_por"])
        assertEquals(
            listOf("pj", "actitud"),
            entries
                .last()
                .fields.keys
                .toList(),
        )
    }

    @Test
    fun `a highlighted link is an entry with destacada_por and a plain one is a reference alone`() {
        val knows = link(LinkKind.FREQUENTS, lyra, port, n = 1)
        link(LinkKind.FREQUENTS, lyra, bay, n = 2)
        links.addHighlight(knows.id, lyra.id, at(9))
        val items =
            porting
                .export()
                .single { it.ref == lyra }
                .header
                .items("conoce")
        assertEquals(entry(null, "destino" to reference(port), "destacada_por" to holders(lyra)), items.first())
        assertEquals(reference(bay), items.last())
    }

    @Test
    fun `mentions are never exported`() {
        val mention = Link(Uuid.generateV7(), LinkKind.MENTION, lyra, elira, at(1), field = MentionField.BONDS)
        links.replaceMentions(lyra.id, MentionField.BONDS, listOf(mention))
        assertTrue(porting.export().isEmpty())
    }

    @Test
    fun `free relations keep every attribute and sort by creation`() {
        val rival =
            FreeRelation(
                Uuid.generateV7(),
                lyra,
                elira,
                "rival de",
                "rival de",
                listOf("rivalidad", "Amistad"),
                RelationValidity.PAST,
                draft = true,
                description = "Se pelearon",
                highlighted = true,
                createdAt = at(5),
                updatedAt = at(6),
            )
        relations.insert(rival)
        relation(lyra, borin, "amiga de", n = 1)
        val entries =
            porting
                .export()
                .single()
                .header
                .entries("relaciones")
        assertEquals(
            listOf("amiga de", "rival de"),
            entries.map { (it.fields["etiqueta"] as PortableValue.Text).value },
        )
        val fields = entries.last().fields
        assertEquals(
            listOf(
                "destino",
                "etiqueta",
                "etiqueta_inversa",
                "categorias",
                "vigencia",
                "borrador",
                "destacada",
                "descripcion",
                "creado",
                "modificado",
            ),
            fields.keys.toList(),
        )
        assertEquals(text("pasada"), fields["vigencia"])
        assertEquals(list(text("rivalidad"), text("Amistad")), fields["categorias"])
        assertEquals(
            listOf("destino", "etiqueta", "creado", "modificado"),
            entries
                .first()
                .fields.keys
                .toList(),
        )
    }

    @Test
    fun `import recreates the lists in order, with the highlights and the relation dates`() {
        val knows = link(LinkKind.FREQUENTS, lyra, port, n = 1)
        link(LinkKind.FREQUENTS, lyra, bay, n = 2)
        attitude(elira, lyra, 3, "TRUSTS", "Nota")
        links.addHighlight(knows.id, lyra.id, at(9))
        val rival = relation(lyra, elira, "rival de", n = 10)
        links.addHighlight(rival.id, lyra.id, at(11))
        val exported = porting.export()

        val otherLinks = FakeLinks()
        val other = LinksPorting(otherLinks, FakeFreeRelations(otherLinks))
        other.import(exported, now)

        val imported = otherLinks.rows.filter { it.kind == LinkKind.FREQUENTS }
        assertEquals(listOf(port.id, bay.id), imported.map { it.target.id })
        assertTrue(imported.zipWithNext().all { (a, b) -> a.createdAt < b.createdAt })
        assertTrue(imported.all { it.createdAt >= now })
        assertEquals(1, otherLinks.highlights.count { it.second == lyra.id && it.first == imported.first().id })
        assertEquals(1, otherLinks.freeRelations.size)
        assertEquals(at(10), otherLinks.freeRelations.single().createdAt)
        assertEquals(1, otherLinks.highlights.count { it.first == otherLinks.freeRelations.single().id })
        assertEquals(exported, other.export())
    }

    @Test
    fun `a destination of the wrong type, a repeated link and a foreign highlight are errors`() {
        val foreign = entry(7, "destino" to reference(bay), "destacada_por" to holders(lyra))
        val part =
            partOf(
                elira,
                "frecuenta",
                reference(port, line = 4),
                reference(port, line = 5),
                reference(guild, 6),
                foreign,
            )
        val problems = porting.check(listOf(part), emptySet())
        assertEquals(listOf(5, 6, 7), problems.map { it.line })
        assertTrue(problems.none { it.warning })
    }

    @Test
    fun `a highlight by a PC that is one end of the link is accepted`() {
        val highlighted = entry(null, "destino" to reference(port), "destacada_por" to holders(lyra))
        assertTrue(porting.check(listOf(partOf(lyra, "conoce", highlighted)), emptySet()).isEmpty())
    }

    @Test
    fun `an attitude must point to a PC once and keep its note short`() {
        val ok = entry(3, "pj" to reference(lyra), "actitud" to text("neutral"))
        val again = entry(4, "pj" to reference(lyra), "actitud" to text("hostil"))
        val long = entry(5, "pj" to reference(tarn), "actitud" to text("hostil"), "nota" to text("x".repeat(501)))
        val notPc = entry(6, "pj" to reference(borin), "actitud" to text("hostil"))
        val problems = porting.check(listOf(partOf(elira, "actitudes", ok, again, long, notPc)), emptySet())
        assertEquals(listOf(4, 5, 6), problems.map { it.line })
    }

    @Test
    fun `free relations follow the rules of spec 009`() {
        fun relationEntry(
            target: EntityRef,
            label: String,
            line: Int,
            extra: Pair<String, PortableValue>? = null,
        ) = entry(line, "destino" to reference(target), "etiqueta" to text(label), *listOfNotNull(extra).toTypedArray())
        val part =
            partOf(
                lyra,
                "relaciones",
                relationEntry(elira, "rival de", 3),
                relationEntry(elira, "RIVAL de", 4),
                relationEntry(lyra, "de sí misma", 5),
                relationEntry(borin, "x".repeat(81), 6),
                relationEntry(borin, "ok", 7, "categorias" to list(text("c".repeat(41)))),
                relationEntry(borin, "inversa", 8, "etiqueta_inversa" to text("i".repeat(81))),
                relationEntry(tarn, "otra", 9, "destacada_por" to holders(borin)),
                relationEntry(tarn, "buena", 10, "destacada_por" to holders(tarn)),
            )
        val problems = porting.check(listOf(part), emptySet())
        assertEquals(listOf(4, 5, 6, 7, 8, 9), problems.map { it.line })
    }

    @Test
    fun `categories take the spelling already used`() {
        relation(lyra, elira, "primera", n = 1)
        relations.update(links.freeRelations.single().copy(categories = listOf("Amistad")))
        val categories = list(text("amistad"), text("AMISTAD"))
        val segunda =
            entry(
                null,
                "destino" to reference(borin),
                "etiqueta" to text("segunda"),
                "categorias" to categories,
            )
        porting.import(listOf(partOf(lyra, "relaciones", segunda)), now)
        assertEquals(listOf("Amistad"), links.freeRelations.last().categories)
    }

    @Test
    fun `links own no entity name`() {
        assertNull(porting.nameOf(PortablePart(elira, emptyMap())))
    }
}
