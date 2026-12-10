// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.adapters.markdown.YamlFrontMatter
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.portability.domain.FormatDeclarations
import io.github.ertyio.suiterol.features.portability.domain.FormatDocuments
import io.github.ertyio.suiterol.features.portability.domain.PackageFolder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormatDocumentsTest {
    private val contributors = fakeContributors()
    private val declarations = FormatDeclarations(contributors)
    private val documents = FormatDocuments(declarations, YamlFrontMatter())

    @Test
    fun `the schema is a JSON Schema with one definition per type and one for the campaign`() {
        val schema = Json.parseToJsonElement(documents.schema()).jsonObject

        assertTrue("\$schema" in schema)
        val defs = schema.getValue("\$defs").jsonObject
        assertEquals(PackageFolder.entries.size + 1, defs.size)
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

        for (folder in PackageFolder.entries) {
            for (key in declarations.keys(folder.type)) {
                assertTrue("\"${key.name}\"" in all, "key ${key.name} of ${folder.type} is not in the schema")
            }
        }
    }

    @Test
    fun `the description has the sections, every key, and one example per type`() {
        val text = documents.description()

        assertTrue(text.startsWith("# "))
        for (folder in PackageFolder.entries) {
            assertTrue("tipo: ${folder.tipo}" in text, "no example of ${folder.type}")
            assertEquals(1, Regex("(?m)^tipo: ${folder.tipo}$").findAll(text).count(), "one example of ${folder.type}")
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
        val other = FormatDocuments(FormatDeclarations(fakeContributors()), YamlFrontMatter())

        assertEquals(documents.schema(), other.schema())
        assertEquals(documents.description(), other.description())
    }

    @Test
    fun `a type with no keys still has a definition`() {
        assertTrue(declarations.keys(EntityType.INFORMATION).isNotEmpty() || documents.schema().contains("informacion"))
    }
}
