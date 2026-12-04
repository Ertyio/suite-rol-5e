// SPDX-License-Identifier: AGPL-3.0-or-later
import groovy.json.JsonSlurper
import io.github.ertyio.suiterol.buildlogic.licences.LicenceDep
import io.github.ertyio.suiterol.buildlogic.licences.LicenceRules
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * FR-015: the licence rules of config/licences, run on the fixtures in config/licences/fixtures. A disallowed
 * and an unknown licence must fail, naming dependency, version and licence; the allowed fixture must pass.
 */
class LicenceFixturesTest {
    private val rulesDir = File(System.getProperty("licences.dir") ?: "../config/licences").canonicalFile
    private val rules = LicenceRules(rulesDir)

    private fun deps(json: Map<*, *>): List<LicenceDep> =
        (json["dependencies"] as List<*>).map { e ->
            e as Map<*, *>
            LicenceDep(
                e["scope"].toString(),
                e["group"].toString(),
                e["name"].toString(),
                e["version"].toString(),
                "fixture",
                (e["licences"] as List<*>).map { l ->
                    if (l is Map<*, *>) l["name"]?.toString() to l["url"]?.toString() else l.toString() to null
                },
            )
        }

    @TestFactory
    fun fixtures(): List<DynamicTest> {
        val files = rulesDir.resolve("fixtures").listFiles { f -> f.name.endsWith(".json") }.orEmpty().sortedBy { it.name }
        assertTrue(files.any { (JsonSlurper().parse(it) as Map<*, *>)["expectFailure"] == true }, "no failing fixture")
        return files.map { file ->
            DynamicTest.dynamicTest(file.name) {
                val json = JsonSlurper().parse(file) as Map<*, *>
                val violations = rules.violations(deps(json)).joinToString("\n")
                if (json["expectFailure"] == true) {
                    if (violations.isEmpty()) fail("${file.name}: expected the check to fail but it passed")
                    (json["mustMention"] as? List<*>).orEmpty().forEach {
                        assertTrue(it.toString() in violations, "${file.name}: message does not mention $it:\n$violations")
                    }
                } else {
                    assertEquals("", violations, "${file.name}: expected to pass")
                }
            }
        }
    }

    @Test
    fun `an exception lets a build-test dependency pass but never a runtime one`(
        @TempDir dir: File,
    ) {
        rulesDir.resolve("names.json").copyTo(dir.resolve("names.json"))
        dir.resolve("allowed.json").writeText(
            """
            { "runtime": ["MIT"], "buildTestExtra": [],
              "exceptions": [{ "dependency": "org.example:odd-lib", "reason": "test" }] }
            """.trimIndent(),
        )
        val withException = LicenceRules(dir)
        fun dep(scope: String) = LicenceDep(scope, "org.example", "odd-lib", "1.0.0", "test", listOf("Odd Licence" to null))
        assertEquals(emptyList(), withException.violations(listOf(dep("buildTest"))))
        assertTrue("org.example:odd-lib" in withException.violations(listOf(dep("runtime"))).single())
    }
}
