// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ArchitectureRulesTest {
    private val repoRoot = File(System.getProperty("suiterol.repoRoot"))
    private val fixturesDir = File(System.getProperty("suiterol.fixturesDir"))

    // Production code of the modules that exist; rules about features pass vacuously until M1a.
    private fun productionScope(): KoScope =
        Konsist.scopeFromDirectories(
            listOf("core", "features", "adapters", "apps")
                .map { File(repoRoot, it) }
                .filter { it.isDirectory }
                .flatMap { dir -> dir.walkTopDown().filter { it.name == "main" && it.parentFile.name == "src" } }
                .map { it.relativeTo(repoRoot).path },
        )

    private fun scopeOf(dir: File): KoScope = Konsist.scopeFromDirectory(dir.relativeTo(repoRoot).path)

    private fun fixtureScope(rule: String): KoScope = scopeOf(File(fixturesDir, rule))

    @Test
    fun `every rule has a violating fixture directory`() {
        assertEquals(
            ALL_RULES.keys,
            fixturesDir
                .listFiles { f -> f.isDirectory }
                .orEmpty()
                .map { it.name }
                .toSet(),
        )
    }

    @Test
    fun `rules hold on the production scope`() {
        val scope = productionScope()
        val violations = ALL_RULES.flatMap { (name, rule) -> rule(scope).map { "$name: $it" } }
        assertTrue(violations.isEmpty(), violations.joinToString("\n"))
    }

    @Test
    fun `each rule fails on its violating fixture`() {
        ALL_RULES.forEach { (name, rule) ->
            val violations = rule(fixtureScope(name))
            assertTrue(violations.isNotEmpty(), "Rule '$name' did not fail on its fixture")
        }
    }

    @Test
    fun `rules hold on the compliant fixture`() {
        // The compliant fixture proves the rules are not trivially failing.
        val compliant = scopeOf(File(fixturesDir.parentFile, "fixtures-ok"))
        val violations = ALL_RULES.flatMap { (name, rule) -> rule(compliant).map { "$name: $it" } }
        assertTrue(violations.isEmpty(), violations.joinToString("\n"))
    }
}
