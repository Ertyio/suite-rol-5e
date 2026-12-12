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
    fun `the production scope covers the character-classes and knowledge modules`() {
        val packages = productionScope().files.mapNotNull { it.packagee?.name }.toSet()
        for (feature in listOf("characterclasses", "knowledge")) {
            assertTrue(
                packages.any { it.startsWith("$ROOT_PACKAGE.features.$feature.") },
                "No file of feature '$feature' in the production scope",
            )
        }
    }

    @Test
    fun `knowledge imports no other feature`() {
        val scope = productionScope()
        assertTrue(
            scope.files.any {
                it.packagee
                    ?.name
                    .orEmpty()
                    .startsWith("$ROOT_PACKAGE.features.knowledge.")
            },
        )
        val violations = featureDoesNotImportAnotherFeature(scope).filter { it.contains("feature 'knowledge' imports") }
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
    fun `the entity type rule reports each file of its fixture`() {
        val violations = entityTypeNamedOnlyWhereAllowed(fixtureScope("entity-type-named-outside"))
        for (file in listOf("Beta.kt", "BetaImported.kt", "GammaType.kt", "GammaOther.kt", "TypesHelper.kt")) {
            assertTrue(
                violations.any { it.contains("/$file:") },
                "$file not reported:\n${violations.joinToString("\n")}",
            )
        }
    }

    @Test
    fun `every exempt file exists and still names an entity type`() {
        val named = productionScope().files.associate { it.repoPath() to it.namedEntityTypes() }
        val stale = ENTITY_TYPE_EXEMPT_FILES.keys.filter { named[it].isNullOrEmpty() }
        assertTrue(stale.isEmpty(), "Exempt files missing or naming no entity type:\n${stale.joinToString("\n")}")
    }

    @Test
    fun `rules hold on the compliant fixture`() {
        // The compliant fixture proves the rules are not trivially failing.
        val compliant = scopeOf(File(fixturesDir.parentFile, "fixtures-ok"))
        val violations = ALL_RULES.flatMap { (name, rule) -> rule(compliant).map { "$name: $it" } }
        assertTrue(violations.isEmpty(), violations.joinToString("\n"))
    }
}
