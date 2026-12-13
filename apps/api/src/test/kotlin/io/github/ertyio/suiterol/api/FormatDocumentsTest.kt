// SPDX-License-Identifier: AGPL-3.0-or-later
// Test code: long scenarios and fixtures read better whole.
@file:Suppress("LongMethod", "NestedBlockDepth", "MaxLineLength", "MagicNumber")

package io.github.ertyio.suiterol.api

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.fasterxml.jackson.databind.node.ObjectNode
import com.networknt.schema.JsonSchemaFactory
import com.networknt.schema.SpecVersion
import io.github.ertyio.suiterol.adapters.markdown.YamlFrontMatter
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.portability.domain.YamlList
import io.github.ertyio.suiterol.features.portability.domain.YamlMap
import io.github.ertyio.suiterol.features.portability.domain.YamlNode
import io.github.ertyio.suiterol.features.portability.domain.YamlScalar
import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Spec 013 FR-012: `format/v2/FORMATO.md` and `format/v2/esquema.json` are the documents the contributors generate,
 * and every example of `FORMATO.md` is valid against `esquema.json` and imports.
 */
class FormatDocumentsTest {
    private val folder: Path = Path.of(System.getProperty("user.dir")).resolve("../../$FORMAT_DIR").normalize()
    private val generated = generateFormatFiles()

    /** The document without the minimal package, which is several files of one package (spec 018, `MinimalPackageTest`). */
    private val perTypeSections = generated.description.substringBefore("\n## Un paquete mínimo\n")
    private val folderOfTipo: Map<String, String> = packageFolders()

    @Test
    fun `generation is deterministic`() {
        val again = generateFormatFiles()
        assertEquals(generated.description, again.description)
        assertEquals(generated.schema, again.schema)
    }

    @Test
    fun `the committed documents are the generated ones`() {
        assertNull(formatDrift(folder, generated))
    }

    @Test
    fun `a missing or modified document fails naming the folder and the update task`() {
        val tampered = FormatFiles(generated.description + "\nextra", generated.schema)
        val message = assertNotNull(formatDrift(folder, tampered))
        assertContains(message, "format/v2/FORMATO.md")
        assertContains(message, "formatUpdate")
        val missing = assertNotNull(formatDrift(folder.resolve("no-existe"), generated))
        assertContains(missing, "FORMATO.md, esquema.json")
        assertContains(missing, "formatUpdate")
    }

    @Test
    fun `every example of FORMATO md validates against esquema json`() {
        val schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012).getSchema(generated.schema)
        val examples = examplesOf(perTypeSections)
        assertEquals(EntityType.entries.size + 1, examples.size, "one example per type and one of Campaña.md")
        for (example in examples) {
            val header = YamlFrontMatter().read(example).header
            val problems = schema.validate(toJson(header))
            assertTrue(problems.isEmpty(), "example is invalid: $problems\n$example")
        }
    }

    @Test
    fun `every example of FORMATO md imports`() {
        val examples = examplesOf(perTypeSections)
        val files = LinkedHashMap<String, ByteArray>()
        for (example in examples) {
            val header = YamlFrontMatter().read(example).header
            val values = header.entries.associate { it.key to (it.value as? YamlScalar)?.text }
            val folderOf = values["tipo"]?.let { folderOfTipo[it] }
            val name = values["nombre"] ?: values["titulo"] ?: "ejemplo"
            files[if (folderOf == null) "Campaña.md" else "$folderOf/$name.md"] = example.encodeToByteArray()
        }
        val bytes = PortabilityFixtures.zipOf(files)
        val dataDir = Files.createTempDirectory("suite-portability-examples")
        try {
            Composition(dataDir).use { composition ->
                testApplication {
                    application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                    val check = client.postPackage("/api/campaigns/import/check", bytes)
                    assertEquals(HttpStatusCode.OK, check.status, check.bodyAsText())
                    assertContains(check.bodyAsText(), "\"importable\":true")
                    val imported = client.postPackage("/api/campaigns/import", bytes)
                    assertEquals(HttpStatusCode.Created, imported.status, imported.bodyAsText())
                }
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    /** The files shown in the fenced blocks of the document, as they would be in a package. */
    private fun examplesOf(document: String): List<String> =
        Regex("```markdown\n(.*?)\n```", RegexOption.DOT_MATCHES_ALL)
            .findAll(document)
            .map {
                it.groupValues[1] + "\n"
            }.toList()

    private fun toJson(node: YamlNode): JsonNode =
        when (node) {
            is YamlMap -> {
                ObjectNode(JsonNodeFactory.instance).also { out ->
                    node.entries.forEach { out.set<JsonNode>(it.key, toJson(it.value)) }
                }
            }

            is YamlList -> {
                ArrayNode(JsonNodeFactory.instance).also { out -> node.items.forEach { out.add(toJson(it)) } }
            }

            is YamlScalar -> {
                scalar(node)
            }
        }

    private fun scalar(node: YamlScalar): JsonNode {
        val mapper = ObjectMapper()
        return when {
            node.isNull -> mapper.nodeFactory.nullNode()
            node.quoted -> mapper.nodeFactory.textNode(node.text)
            node.text == "true" || node.text == "false" -> mapper.nodeFactory.booleanNode(node.text.toBoolean())
            node.text.toLongOrNull() != null -> mapper.nodeFactory.numberNode(node.text.toLong())
            else -> mapper.nodeFactory.textNode(node.text)
        }
    }
}

/** The folder of each `tipo`, as the types declare them. */
private fun packageFolders(): Map<String, String> {
    val dataDir = Files.createTempDirectory("suite-rol-5e-folders")
    try {
        return Composition(dataDir).use { composition ->
            composition.detached { context -> context.packageEntries.associate { it.tipo to it.folder } }
        }
    } finally {
        dataDir.toFile().deleteRecursively()
    }
}
