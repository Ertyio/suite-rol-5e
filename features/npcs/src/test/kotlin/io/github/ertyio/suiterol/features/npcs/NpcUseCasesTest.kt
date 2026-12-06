// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.npcs

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.FieldError
import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.npcs.application.DuplicateNpcName
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.npcs.application.NpcDescriber
import io.github.ertyio.suiterol.features.npcs.application.NpcNotFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class NpcUseCasesTest {
    private val world = World()

    private fun fieldErrors(block: () -> Unit): List<FieldError> = assertFailsWith<InvalidFields> { block() }.errors

    @Test
    fun `creates an NPC with only a name`() {
        val npc = world.create(NewNpc("  Elira "))
        assertEquals("Elira", npc.name)
        assertNull(npc.description)
        assertNull(npc.motivations)
        assertEquals(emptyList(), npc.roles)
        assertEquals(npc, world.get(npc.id))
    }

    @Test
    fun `an empty name and long fields are rejected`() {
        assertEquals(listOf(FieldError("name", FieldErrorCode.REQUIRED)), fieldErrors { world.create(NewNpc(" ")) })
        assertEquals(
            listOf(
                FieldError("name", FieldErrorCode.TOO_LONG),
                FieldError("disambiguator", FieldErrorCode.TOO_LONG),
                FieldError("description", FieldErrorCode.TOO_LONG),
                FieldError("motivations", FieldErrorCode.TOO_LONG),
                FieldError("roles", FieldErrorCode.TOO_LONG),
            ),
            fieldErrors {
                val long = "x".repeat(10_001)
                world.create(NewNpc("x".repeat(121), "x".repeat(61), long, long, listOf("x".repeat(41))))
            },
        )
        assertEquals(0, world.repository.rows.size)
    }

    @Test
    fun `roles are trimmed and repeated ones dropped`() {
        val npc = world.create(NewNpc("Elira", roles = listOf("mercader", " informante ", "Mercader", "mercader ")))
        assertEquals(listOf("mercader", "informante"), npc.roles)
    }

    @Test
    fun `the same name ignoring case and accents is a duplicate listing the matches`() {
        val first = world.add("Elíra")
        val error = assertFailsWith<DuplicateNpcName> { world.create(NewNpc("  ELIRA ")) }
        assertEquals(listOf(first), error.matches.map { it.id })
        assertEquals(1, world.repository.rows.size)
    }

    @Test
    fun `a new disambiguator allows the same name and a used one does not`() {
        world.add("Elira")
        val second = world.add("Elira", "del puerto")
        val error = assertFailsWith<DuplicateNpcName> { world.create(NewNpc("elira", "Del Puerto")) }
        assertEquals(listOf(second), error.matches.map { it.id })
        world.create(NewNpc("Elira", "la herrera"))
    }

    @Test
    fun `without disambiguator every NPC of that name is listed`() {
        world.add("Elira")
        world.add("Elira", "del puerto")
        assertEquals(2, assertFailsWith<DuplicateNpcName> { world.create(NewNpc("Elira")) }.matches.size)
    }

    @Test
    fun `renaming to the name of another NPC is rejected, to its own name is not`() {
        val elira = world.add("Elira")
        val brunilda = world.add("Brunilda")
        assertFailsWith<DuplicateNpcName> { world.update(brunilda, NpcChanges(name = Change.Set("ELIRA"))) }
        assertEquals("Brunilda", world.get(brunilda).name)
        assertEquals("ELIRA", world.update(elira, NpcChanges(name = Change.Set("ELIRA"))).name)
        val renamed = NpcChanges(name = Change.Set("Elira"), disambiguator = Change.Set("la herrera"))
        assertEquals("la herrera", world.update(brunilda, renamed).disambiguator)
    }

    @Test
    fun `changing another field does not trigger the duplicate rule`() {
        world.add("Elira")
        val second = world.add("Elira", "del puerto")
        assertEquals("Mercader", world.update(second, NpcChanges(description = Change.Set("Mercader"))).description)
    }

    @Test
    fun `update keeps absent values and clears nulls`() {
        val id = world.create(NewNpc("Elira", "del puerto", "Mercader", "Pagar la deuda", listOf("mercader"))).id
        val kept = world.update(id, NpcChanges(roles = Change.Set(listOf("informante"))))
        assertEquals("del puerto", kept.disambiguator)
        assertEquals("Pagar la deuda", kept.motivations)
        assertEquals(listOf("informante"), kept.roles)
        val cleared = world.update(id, NpcChanges(disambiguator = Change.Set(null), motivations = Change.Set(" ")))
        assertNull(cleared.disambiguator)
        assertNull(cleared.motivations)
    }

    @Test
    fun `unknown NPC is not found`() {
        assertFailsWith<NpcNotFound> { world.get(Uuid.random()) }
        assertFailsWith<NpcNotFound> { world.update(Uuid.random(), NpcChanges()) }
    }

    @Test
    fun `the list is ordered ignoring case and accents`() {
        for (name in listOf("Zoe", "bruno", "Ángel", "Ágata", "Carla")) world.add(name)
        assertEquals(listOf("Ágata", "Ángel", "bruno", "Carla", "Zoe"), world.list().map { it.name })
    }

    @Test
    fun `suggests the used roles by prefix ignoring case, sorted and without repeats`() {
        world.add("Elira", roles = listOf("mercader", "informante"))
        world.add("Brunilda", roles = listOf("marinera", "Mercader"))
        assertEquals(listOf("marinera", "Mercader"), world.suggestions("m"))
        assertEquals(listOf("Mercader"), world.suggestions("MER"))
        assertEquals(emptyList(), world.suggestions("z"))
    }

    @Test
    fun `suggestions include the roles of the PCs`() {
        world.add("Elira", roles = listOf("mercader"))
        world.pcRoles += listOf("mercenario", "explorador")
        assertEquals(listOf("mercader", "mercenario"), world.suggestions("mer"))
    }

    @Test
    fun `suggestions are limited to 20`() {
        world.add("Elira", roles = (1..30).map { "rol%02d".format(it) })
        assertEquals(20, world.suggestions("rol").size)
    }

    @Test
    fun `every write indexes the NPC inside a transaction`() {
        val new = NewNpc("Elira", "del puerto", "Mercader", "Pagar la deuda", listOf("mercader", "informante"))
        val id = world.create(new).id
        world.update(id, NpcChanges(name = Change.Set("Elira Vance")))
        assertEquals(2, world.transactions.runs)
        val document = world.indexer.documents.last()
        assertEquals(EntityType.NPC, document.ref.type)
        assertEquals(id, document.ref.id)
        assertEquals(
            mapOf(
                "name" to "Elira Vance",
                "disambiguator" to "del puerto",
                "description" to "Mercader",
                "motivations" to "Pagar la deuda",
                "tags" to "mercader, informante",
            ),
            document.fields.associate { it.key to it.text },
        )
        assertEquals(false, document.fields.any { it.secret })
    }

    @Test
    fun `a rejected write indexes nothing`() {
        world.add("Elira")
        val before = world.indexer.documents.size
        assertFailsWith<DuplicateNpcName> { world.create(NewNpc("Elira")) }
        assertFailsWith<InvalidFields> { world.create(NewNpc("")) }
        assertEquals(before, world.indexer.documents.size)
    }

    @Test
    fun `the describer summarises and builds the search document`() {
        val id = world.add("Elira", "del puerto")
        val describer = NpcDescriber(world.repository, world.locationNames, world.organizationNames)
        assertEquals(EntityType.NPC, describer.type)
        assertEquals("del puerto", describer.summary(id)?.disambiguator)
        assertEquals(id, describer.searchDocument(id)?.ref?.id)
        assertNull(describer.summary(Uuid.random()))
        assertNull(describer.searchDocument(Uuid.random()))
        assertNull(describer.searchDocument(id)?.fields?.find { it.key == "locations" })
    }

    @Test
    fun `the search document has a non-secret locations field when the NPC frequents locations`() {
        val id = world.add("Elira")
        world.locationNames.names[id] = listOf("La Sirena Varada", "Puerto Gris")
        val describer = NpcDescriber(world.repository, world.locationNames, world.organizationNames)
        val field = describer.searchDocument(id)!!.fields.single { it.key == "locations" }
        assertEquals("La Sirena Varada, Puerto Gris", field.text)
        assertEquals(false, field.secret)
    }

    @Test
    fun `updating an NPC keeps its locations field in the search document`() {
        val id = world.add("Elira")
        world.locationNames.names[id] = listOf("Puerto Gris")
        world.update(id, NpcChanges(description = Change.Set("Una marinera")))
        val document = world.indexer.documents.last()
        assertEquals("Puerto Gris", document.fields.single { it.key == "locations" }.text)
    }

    @Test
    fun `the search document has a non-secret organizations field when the NPC belongs to organizations`() {
        val id = world.add("Elira")
        val describer = NpcDescriber(world.repository, world.locationNames, world.organizationNames)
        assertNull(describer.searchDocument(id)!!.fields.find { it.key == "organizations" })
        world.organizationNames.names[id] = listOf("Gremio de la Marea", "Culto del Abismo")
        val field = describer.searchDocument(id)!!.fields.single { it.key == "organizations" }
        assertEquals("Gremio de la Marea, Culto del Abismo", field.text)
        assertEquals(false, field.secret)
    }

    @Test
    fun `updating an NPC keeps its organizations field in the search document`() {
        val id = world.add("Elira")
        world.organizationNames.names[id] = listOf("Gremio de la Marea")
        world.update(id, NpcChanges(description = Change.Set("Una marinera")))
        val document = world.indexer.documents.last()
        assertEquals("Gremio de la Marea", document.fields.single { it.key == "organizations" }.text)
    }
}
