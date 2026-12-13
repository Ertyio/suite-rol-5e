// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.adapters.markdown.YamlFrontMatter
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.portability.domain.FormatDeclarations
import io.github.ertyio.suiterol.features.portability.domain.FormatDocuments
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormatDocumentsTest {
    private val entries = SampleFixture.entries()
    private val contributors = fakeContributors()
    private val declarations = FormatDeclarations(contributors, entries)
    private val documents = FormatDocuments(declarations, YamlFrontMatter())

    @Test
    fun `the schema is a JSON Schema with one definition per type and one for the campaign`() {
        val schema = Json.parseToJsonElement(documents.schema()).jsonObject

        assertTrue("\$schema" in schema)
        val defs = schema.getValue("\$defs").jsonObject
        assertEquals(entries.size + 1, defs.size)
    }

    @Test
    fun `the schema declares every key of every type`() {
        val schema =
            Json
                .parseToJsonElement(documents.schema())
                .jsonObject
                .getValue("\$defs")
                .jsonObject
        val all = schema.values.map { (it as JsonObject).toString() }.joinToString("\n")

        for (folder in entries) {
            for (key in declarations.keys(folder.type)) {
                assertTrue("\"${key.name}\"" in all, "key ${key.name} of ${folder.type} is not in the schema")
            }
        }
    }

    @Test
    fun `the description has the sections, every key, and one example per type`() {
        val text = documents.description()

        assertTrue(text.startsWith("# "))
        assertTrue("\n## Cómo elegir el tipo\n" in text, "the guide to choose the type (spec 018 FR-010)")
        // The minimal package at the end has its own files of some types (spec 018 FR-011).
        val perType = text.substringBefore("\n## Un paquete mínimo\n")
        assertTrue(perType.length < text.length, "the minimal package is missing")
        for (folder in entries) {
            assertTrue("tipo: ${folder.tipo}" in text, "no example of ${folder.type}")
            assertEquals(
                1,
                Regex("(?m)^tipo: ${folder.tipo}$").findAll(perType).count(),
                "one example of ${folder.type}",
            )
            for (key in declarations.keys(
                folder.type,
            )) {
                assertTrue("`${key.name}`" in text, "key ${key.name} is not described")
            }
        }
        assertTrue("formato: 2" in text)
        assertTrue("## Vínculos (generado: se ignora al importar)" in text)
    }

    @Test
    fun `the same declarations give the same documents`() {
        val other = FormatDocuments(FormatDeclarations(fakeContributors(), entries), YamlFrontMatter())

        assertEquals(documents.schema(), other.schema())
        assertEquals(documents.description(), other.description())
    }

    @Test
    fun `a type with no keys still has a definition`() {
        assertTrue(declarations.keys(EntityType.INFORMATION).isNotEmpty() || documents.schema().contains("informacion"))
    }
}
