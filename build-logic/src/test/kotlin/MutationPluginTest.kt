// SPDX-License-Identifier: AGPL-3.0-or-later
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** TestKit tests of `suite.mutation`: PIT is skipped without main sources, still strict with them (review F13). */
class MutationPluginTest {
    @TempDir
    lateinit var projectDir: File

    private val catalog = File("../gradle/libs.versions.toml").canonicalFile

    private fun write(
        path: String,
        content: String,
    ) {
        File(projectDir, path).apply { parentFile.mkdirs() }.writeText(content)
    }

    private fun sampleProject(withSources: Boolean) {
        write(
            "settings.gradle.kts",
            """
            dependencyResolutionManagement {
                repositories {
                    mavenCentral()
                }
            }
            rootProject.name = "sample"
            """.trimIndent() + "\n",
        )
        // Gradle imports gradle/libs.versions.toml as `libs` by itself. A copy keeps the absolute path of the
        // checkout out of the generated settings file, where ktlint rejected it on long worktree paths.
        catalog.copyTo(File(projectDir, "gradle/libs.versions.toml"))
        write(
            "gradle.properties",
            "org.gradle.jvmargs=-Xmx512m\nkotlin.compiler.execution.strategy=in-process\norg.gradle.daemon=false\n",
        )
        // The default target (io.github.ertyio.suiterol.*) matches nothing in the sample: a misconfigured target.
        write("build.gradle.kts", "plugins {\n    id(\"suite.mutation\")\n}\n")
        if (withSources) {
            write("src/main/kotlin/sample/Greeter.kt", "package sample\n\nfun greet(): String = \"hello\"\n")
            write(
                "src/test/kotlin/sample/GreeterTest.kt",
                "package sample\n\nimport kotlin.test.Test\nimport kotlin.test.assertEquals\n\n" +
                    "class GreeterTest {\n    @Test\n    fun greets() = assertEquals(\"hello\", greet())\n}\n",
            )
        }
    }

    private fun runner() =
        GradleRunner
            .create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments("pitest", "--stacktrace")

    @Test
    fun `pitest is skipped in a module without main Kotlin sources`() {
        sampleProject(withSources = false)
        val result = runner().build()
        assertEquals(TaskOutcome.SKIPPED, result.task(":pitest")?.outcome)
    }

    @Test
    fun `pitest still fails for a misconfigured target in a module with sources`() {
        sampleProject(withSources = true)
        val result = runner().buildAndFail()
        assertContains(result.output, "No mutations found")
    }
}
