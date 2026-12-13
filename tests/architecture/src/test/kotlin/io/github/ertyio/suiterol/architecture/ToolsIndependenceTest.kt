// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * NFR-001 of spec 018: the test campaigns and the generator are development tools, so no production module depends
 * on them. A production module is one under `core`, `features`, `adapters` or `apps`; depending is naming a
 * `:tools:` project in its build file. The rule has a violating and a compliant fixture, like the Konsist rules.
 */
class ToolsIndependenceTest {
    private val repoRoot = File(System.getProperty("suiterol.repoRoot"))
    private val toolsFixturesDir = File(System.getProperty("suiterol.toolsFixturesDir"))

    /** Every build file under the production roots of [root] that names a `:tools:` project, as `path: line`. */
    private fun buildFilesNamingTools(
        root: File,
        buildFileName: String = "build.gradle.kts",
    ): List<String> =
        PRODUCTION_ROOTS
            .map { File(root, it) }
            .filter { it.isDirectory }
            .flatMap { dir ->
                dir
                    .walkTopDown()
                    .onEnter { it.name != "build" && it.name != "node_modules" }
                    .filter { it.isFile && it.name == buildFileName }
                    .flatMap { file ->
                        file.readLines().mapIndexedNotNull { index, line ->
                            if (!line.trimStart().startsWith("//") && TOOLS_PROJECT.containsMatchIn(line)) {
                                "${file.relativeTo(root).path}:${index + 1}: ${line.trim()}"
                            } else {
                                null
                            }
                        }
                    }.toList()
            }

    @Test
    fun `no production module names a tools project`() {
        val violations = buildFilesNamingTools(repoRoot)
        assertTrue(violations.isEmpty(), "Production modules that depend on a tool:\n" + violations.joinToString("\n"))
    }

    @Test
    fun `no convention plugin nor the root build names a tools project`() {
        val scripts =
            File(repoRoot, "build-logic/src").walkTopDown().filter { it.isFile }.toList() +
                File(repoRoot, "build-logic/build.gradle.kts") + File(repoRoot, "build.gradle.kts")
        assertTrue(scripts.size > 2, "no convention plugin found: $scripts")
        val naming = scripts.filter { TOOLS_PROJECT.containsMatchIn(it.readText()) }
        assertEquals(emptyList(), naming.map { it.relativeTo(repoRoot).path })
    }

    @Test
    fun `the rule fails on its violating fixture and names the file and the line`() {
        val violations = buildFilesNamingTools(File(toolsFixturesDir, "violating"), FIXTURE_NAME)
        assertEquals(1, violations.size, violations.toString())
        assertTrue(violations.single().startsWith("features/demo/$FIXTURE_NAME:"), violations.single())
        assertTrue(violations.single().contains(":tools:campaign-packages"), violations.single())
    }

    @Test
    fun `the rule holds on its compliant fixture`() {
        assertEquals(emptyList(), buildFilesNamingTools(File(toolsFixturesDir, "compliant"), FIXTURE_NAME))
    }

    @Test
    fun `the tools module exists and is not depended on by the root build either`() {
        val settings = File(repoRoot, "settings.gradle.kts").readText()
        assertTrue(
            settings.contains("\":tools:campaign-packages\""),
            "settings.gradle.kts does not include the tools module",
        )
        assertTrue(File(repoRoot, "tools/campaign-packages/build.gradle.kts").isFile)
    }

    private companion object {
        // The fixtures are not called build.gradle.kts so that no tool treats them as a build script.
        const val FIXTURE_NAME = "build.gradle.kts.fixture"
        val PRODUCTION_ROOTS = listOf("core", "features", "adapters", "apps")
        val TOOLS_PROJECT = Regex(""":tools:""")
    }
}
