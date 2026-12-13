// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import io.github.ertyio.suiterol.adapters.markdown.YamlFrontMatter
import io.github.ertyio.suiterol.features.portability.domain.YamlList
import io.github.ertyio.suiterol.features.portability.domain.YamlMap
import io.github.ertyio.suiterol.features.portability.domain.YamlNode
import io.github.ertyio.suiterol.features.portability.domain.YamlScalar
import io.github.ertyio.suiterol.tools.campaignpackages.CampaignGenerator
import io.github.ertyio.suiterol.tools.campaignpackages.CampaignPacker
import io.github.ertyio.suiterol.tools.campaignpackages.GeneratorParameters
import io.github.ertyio.suiterol.tools.campaignpackages.PackageFolder
import io.github.ertyio.suiterol.tools.campaignpackages.PackageWriter
import io.github.ertyio.suiterol.tools.campaignpackages.Profile
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of `portability/test-campaign.feature` and `portability/generated-campaigns.feature` (spec 018). The packages
 * come from `tools/campaign-packages`: the unpacked campaign "La Costa Rota" through the packer, and generated
 * campaigns through the generator and the writer. Importing, checking and exporting reuse the steps of spec 013.
 * The generated package is kept in the step instance, which Cucumber creates once per scenario.
 */
class CampaignPackageSteps {
    private var generated: Map<String, String> = emptyMap()

    // --- Packages to import ---

    @Dado("que preparo para importar la campaña de pruebas")
    fun prepareTestCampaign() {
        val folder = checkNotNull(System.getProperty(CAMPAIGN_DIR_KEY)) { "$CAMPAIGN_DIR_KEY is not set" }
        world().portability.toImport = readZip(CampaignPacker.pack(Path.of(folder)))
    }

    @Dado("que la campaña de pruebas está importada")
    fun testCampaignImported() {
        prepareTestCampaign()
        PackageImportSteps().importPackage()
        assertEquals(CREATED, world().status, "importing the test campaign: ${world().body}")
        assertEquals(
            0,
            world()
                .json.jsonObject
                .getValue("warnings")
                .jsonArray.size,
            "warnings: ${world().body}",
        )
        world().campaignId("La Costa Rota")
        world().currentCampaign = "La Costa Rota"
    }

    @Dado("que genero una campaña con el perfil {string} y la semilla {int}")
    fun generateProfile(
        profile: String,
        seed: Int,
    ) = load(Profile.valueOf(profile.uppercase()).counts, seed)

    @Dado("que genero una campaña con {int} elementos de cada tipo y la semilla {int}")
    fun generateMinimum(
        each: Int,
        seed: Int,
    ) = load(PackageFolder.entries.associateWith { each }, seed)

    private fun load(
        counts: Map<PackageFolder, Int>,
        seed: Int,
    ) {
        generated = CampaignGenerator.generate(GeneratorParameters(seed.toLong(), counts))
        world().portability.toImport = readZip(PackageWriter.zip(generated))
    }

    // --- The imported campaign ---

    @Cuando("paso a la campaña importada")
    fun switchToImported() {
        val name =
            world()
                .json.jsonObject
                .getValue("campaign")
                .jsonObject
                .getValue("name")
                .jsonPrimitive.content
        world().campaignId(name)
        world().currentCampaign = name
    }

    @Cuando("exporto la campaña actual")
    fun exportCurrent() = PackageSteps().exportCampaign(checkNotNull(world().currentCampaign))

    @Entonces("la campaña tiene {int} elementos de tipo {string}")
    fun campaignHasCount(
        count: Int,
        type: String,
    ) = assertEquals(count, countOf(type), "elements of type '$type'")

    @Entonces("la campaña importada tiene los elementos del paquete generado")
    fun importedHasGeneratedCounts() {
        for (folder in PackageFolder.entries) {
            val expected = generated.keys.count { it.startsWith(folder.folder + "/") && it.endsWith(".md") }
            assertEquals(expected, countOf(SPANISH_TYPES.getValue(folder)), "elements of ${folder.folder}/")
        }
    }

    private fun countOf(type: String): Int {
        world().get(world().campaignPath(typePath(type)))
        assertEquals(OK, world().status, "listing '$type': ${world().body}")
        val json = world().json
        return if (type == "ubicación") flatten(json).size else json.jsonArray.size
    }

    private fun flatten(tree: JsonElement): List<JsonElement> =
        tree.jsonArray.flatMap { node -> listOf(node) + flatten(node.jsonObject.getValue("children")) }

    // --- Search and fields ---

    @Entonces("entre los resultados hay {int} entidades llamadas {string}")
    fun resultsNamed(
        count: Int,
        name: String,
    ) {
        val names =
            world()
                .json.jsonObject
                .getValue("results")
                .jsonArray
                .map { ServerWorld.display(it) }
        assertEquals(count, names.count { it == name }, "results named '$name' in $names")
    }

    @Entonces("ningún resultado tiene el alias {string}")
    fun noResultHasAlias(alias: String) {
        val aliases =
            world()
                .json.jsonObject
                .getValue("results")
                .jsonArray
                .mapNotNull {
                    (it.jsonObject["alias"] as? JsonElement)
                        ?.takeIf { a ->
                            a !is JsonNull
                        }?.jsonPrimitive
                        ?.content
                }
        assertTrue(alias !in aliases, "no result should match by the alias '$alias': $aliases")
    }

    @Entonces("el campo {string} de la respuesta existe")
    fun fieldExists(field: String) {
        val value = world().json.jsonObject[field]
        assertTrue(value != null && value !is JsonNull, "field '$field' should exist in ${world().body}")
    }

    @Entonces("el campo {string} de la respuesta contiene {string}")
    fun fieldContains(
        field: String,
        text: String,
    ) {
        val value =
            world()
                .json.jsonObject[field]
                ?.jsonPrimitive
                ?.content
                .orEmpty()
        assertTrue(value.contains(text), "field '$field' should contain '$text': $value")
    }

    @Entonces("la información {string} trata de alguna entidad de tipo {string}")
    fun informationAboutType(
        key: String,
        type: String,
    ) {
        val w = world()
        w.get(w.campaignPath("information", w.entityId(INFORMATION_KEY, key)))
        val types =
            w.json.jsonObject
                .getValue("about")
                .jsonArray
                .map {
                    it.jsonObject
                        .getValue("type")
                        .jsonPrimitive.content
                }
        assertTrue(Labels.searchType(type) in types, "'$key' is about $types, none of type '$type'")
    }

    // --- Free relations read from the list of the last answer ---

    @Entonces("la relación {string} de {string} hacia {string} tiene la etiqueta inversa {string}")
    fun relationInverse(
        label: String,
        source: String,
        target: String,
        inverse: String,
    ) = assertEquals(inverse, text(relation(label, source, target), "inverseLabel"), "inverse label of '$label'")

    @Entonces("la relación {string} de {string} hacia {string} no tiene etiqueta inversa")
    fun relationNoInverse(
        label: String,
        source: String,
        target: String,
    ) = assertEquals(null, text(relation(label, source, target), "inverseLabel"), "inverse label of '$label'")

    /** [categories] is `;`-separated and compared as a set. */
    @Entonces("la relación {string} de {string} hacia {string} tiene las categorías {string}")
    fun relationCategories(
        label: String,
        source: String,
        target: String,
        categories: String,
    ) = assertEquals(
        splitList(categories).map { it.trim() }.toSet(),
        relation(label, source, target)
            .getValue("categories")
            .jsonArray
            .map { it.jsonPrimitive.content }
            .toSet(),
        "categories of '$label'",
    )

    /** [validity] is "Vigente", "Pasada", "Futura" or "Sin indicar". */
    @Entonces("la relación {string} de {string} hacia {string} tiene la vigencia {string}")
    fun relationValidity(
        label: String,
        source: String,
        target: String,
        validity: String,
    ) = assertEquals(
        VALIDITIES.getValue(validity),
        text(relation(label, source, target), "validity"),
        "validity of '$label'",
    )

    @Entonces("la relación {string} de {string} hacia {string} es un borrador")
    fun relationIsDraft(
        label: String,
        source: String,
        target: String,
    ) = assertTrue(flag(relation(label, source, target), "draft"), "'$label' should be a draft")

    @Entonces("la relación {string} de {string} hacia {string} no es un borrador")
    fun relationIsNotDraft(
        label: String,
        source: String,
        target: String,
    ) = assertTrue(!flag(relation(label, source, target), "draft"), "'$label' should not be a draft")

    @Entonces("la relación {string} de {string} hacia {string} está destacada")
    fun relationIsHighlighted(
        label: String,
        source: String,
        target: String,
    ) = assertTrue(flag(relation(label, source, target), "highlighted"), "'$label' should be highlighted")

    @Entonces("la relación {string} de {string} hacia {string} no está destacada")
    fun relationIsNotHighlighted(
        label: String,
        source: String,
        target: String,
    ) = assertTrue(!flag(relation(label, source, target), "highlighted"), "'$label' should not be highlighted")

    /** The relation of the list with that label from [source] to [target] (`<tipo>: <clave>`). */
    private fun relation(
        label: String,
        source: String,
        target: String,
    ): JsonObject {
        val json = world().json
        val relations =
            if (json is JsonArray) {
                json.map {
                    it.jsonObject["relation"] as? JsonObject ?: it.jsonObject
                }
            } else {
                listOf(json.jsonObject)
            }
        val sourceId = endId(source)
        val targetId = endId(target)
        return assertNotNull(
            relations.firstOrNull {
                text(it, "label") == label && idOf(it, "source") == sourceId && idOf(it, "target") == targetId
            },
            "no relation '$label' from '$source' to '$target' in ${world().body}",
        )
    }

    private fun idOf(
        relation: JsonObject,
        end: String,
    ) = relation
        .getValue(end)
        .jsonObject
        .getValue("id")
        .jsonPrimitive.content

    private fun endId(end: String): String {
        val parts = checkNotNull(END.matchEntire(end)) { "unknown entity end '$end' (expected '<tipo>: <clave>')" }
        return world().entityId(typeKey(parts.groupValues[1]), parts.groupValues[2])
    }

    private fun text(
        json: JsonObject,
        field: String,
    ): String? = json[field]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content

    private fun flag(
        json: JsonObject,
        field: String,
    ): Boolean = json[field]?.takeIf { it !is JsonNull }?.jsonPrimitive?.boolean ?: false

    // --- The round trip (NFR-003) ---

    @Entonces("el último paquete exportado conserva cada entidad del paquete generado")
    fun exportKeepsGenerated() {
        val exported = checkNotNull(world().portability.exports.lastOrNull()) { "no package exported yet" }
        val reader = YamlFrontMatter()
        val problems = mutableListOf<String>()
        for (folder in PackageFolder.entries) {
            val prefix = folder.folder + "/"
            val wanted = generated.keys.filter { it.startsWith(prefix) && it.endsWith(".md") }.toSet()
            val actual = exported.keys.filter { it.startsWith(prefix) && it.endsWith(".md") }.toSet()
            (wanted - actual).forEach { problems += "$it: missing in the export" }
            (actual - wanted).forEach { problems += "$it: not in the generated package" }
            for (path in wanted.intersect(actual)) {
                differences(reader, path, generated.getValue(path), exported.text(path)).forEach {
                    problems +=
                        "$path: $it"
                }
            }
        }
        assertTrue(problems.isEmpty(), "${problems.size} differences:\n" + problems.take(MAX_LISTED).joinToString("\n"))
    }

    /** Header data and section texts; the generated links section and the preamble of the portrait are not compared. */
    private fun differences(
        reader: YamlFrontMatter,
        path: String,
        expected: String,
        actual: String,
    ): List<String> {
        val result = mutableListOf<String>()
        val e = reader.read(expected.replace("\r\n", "\n"))
        val a = reader.read(actual.replace("\r\n", "\n"))
        val eh = plain(e.header) as Map<*, *>
        val ah = plain(a.header) as Map<*, *>
        for (key in (eh.keys + ah.keys).map { it.toString() }.sorted()) {
            if (eh[key] != ah[key]) result += "header '$key': generated ${eh[key]}, exported ${ah[key]}"
        }
        val es = sectionsOf(expected)
        val ac = sectionsOf(actual)
        if (es != ac) result += "sections differ: generated ${es.map { it.first }}, exported ${ac.map { it.first }}"
        if (Document(expected).preamble().removePrefix(PORTRAIT) !=
            Document(actual).preamble().removePrefix(PORTRAIT)
        ) {
            result += "the text before the sections differs"
        }
        return result.also { check(path.isNotEmpty()) }
    }

    private fun sectionsOf(text: String): List<Pair<String, String>> =
        Document(text).sections().filterNot { it.first.startsWith(GENERATED_LINKS) }

    /** A header as plain data: maps compared by key, lists as multisets (the order of links is not content). */
    private fun plain(node: YamlNode): Any =
        when (node) {
            is YamlScalar -> if (node.isNull) "" else node.text
            is YamlList -> node.items.map(::plain).sortedBy { it.toString() }
            is YamlMap -> node.entries.associate { it.key to plain(it.value) }
        }

    private companion object {
        const val CAMPAIGN_DIR_KEY = "suiterol.testCampaignDir"
        const val CREATED = 201
        const val OK = 200
        const val MAX_LISTED = 25
        const val GENERATED_LINKS = "Vínculos (generado"
        const val PORTRAIT = "![Retrato]"
        val END = Regex("""(PNJ|PJ|ubicación|organización|clase u oficio|concepto|objeto|información): (.+)""")
        val VALIDITIES =
            mapOf("Vigente" to "CURRENT", "Pasada" to "PAST", "Futura" to "FUTURE", "Sin indicar" to "UNSPECIFIED")
        val SPANISH_TYPES =
            mapOf(
                PackageFolder.PJS to "PJ",
                PackageFolder.PNJS to "PNJ",
                PackageFolder.UBICACIONES to "ubicación",
                PackageFolder.ORGANIZACIONES to "organización",
                PackageFolder.INFORMACION to "información",
                PackageFolder.CLASES to "clase u oficio",
                PackageFolder.CONCEPTOS to "concepto",
                PackageFolder.OBJETOS to "objeto",
            )
    }
}
