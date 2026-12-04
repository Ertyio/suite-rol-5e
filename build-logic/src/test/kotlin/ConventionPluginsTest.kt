// SPDX-License-Identifier: AGPL-3.0-or-later
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** TestKit tests: the convention plugins work on a sample project (spec 001, FR-014 / T06). */
class ConventionPluginsTest {
    @TempDir
    lateinit var projectDir: File

    private val catalog = File("../gradle/libs.versions.toml").canonicalFile

    private fun write(path: String, content: String) {
        File(projectDir, path).apply { parentFile.mkdirs() }.writeText(content)
    }

    private fun sampleProject(plugin: String) {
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
        // Keep the nested build small: several builds may share the machine.
        write(
            "gradle.properties",
            "org.gradle.jvmargs=-Xmx512m\nkotlin.compiler.execution.strategy=in-process\norg.gradle.daemon=false\n",
        )
        write("build.gradle.kts", "plugins {\n    id(\"$plugin\")\n}\n")
        write("src/main/kotlin/sample/Greeter.kt", GREETER)
        write(
            "src/test/kotlin/sample/GreeterTest.kt",
            """
            package sample

            import kotlin.test.Test
            import kotlin.test.assertEquals

            class GreeterTest {
                @Test
                fun greets() = assertEquals("hello", greet())
            }

            """.trimIndent(),
        )
    }

    private fun runner(vararg args: String): GradleRunner =
        GradleRunner.create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments(*args, "--stacktrace")

    private fun succeeds(vararg args: String): BuildResult = runner(*args).build()

    private fun fails(vararg args: String): BuildResult = runner(*args).buildAndFail()

    @Test
    fun `suite kotlin-domain runs tests and lint on a sample project`() {
        sampleProject("suite.kotlin-domain")
        val result = succeeds("check")
        assertEquals(TaskOutcome.SUCCESS, result.task(":test")?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(":detekt")?.outcome)
    }

    @Test
    fun `suite kotlin-core fails without MODULE md`() {
        sampleProject("suite.kotlin-core")
        succeeds("apiDump")
        val result = fails("check")
        assertContains(result.output, "has no MODULE.md")
    }

    @Test
    fun `suite kotlin-core passes with MODULE md and an up-to-date api dump`() {
        sampleProject("suite.kotlin-core")
        write("MODULE.md", "# sample\n")
        succeeds("apiDump")
        val result = succeeds("check")
        assertEquals(TaskOutcome.SUCCESS, result.task(":checkModuleContract")?.outcome)
        assertEquals(TaskOutcome.SUCCESS, result.task(":apiCheck")?.outcome)
    }

    @Test
    fun `suite kotlin-core fails when the public API changes without updating the api dump`() {
        sampleProject("suite.kotlin-core")
        write("MODULE.md", "# sample\n")
        succeeds("apiDump")
        write("src/main/kotlin/sample/Greeter.kt", GREETER + FAREWELL)
        val result = fails("apiCheck")
        assertContains(result.output, "API check failed")
    }

    @Test
    fun `suite kotlin-core fails when there is no api dump at all`() {
        sampleProject("suite.kotlin-core")
        write("MODULE.md", "# sample\n")
        val result = fails("apiCheck")
        assertContains(result.output, "apiDump")
    }

    private companion object {
        const val GREETER =
            "package sample\n\nfun greet(name: String = \"world\"): String = if (name.isEmpty()) \"\" else \"hello\"\n"
        const val FAREWELL = "\nfun farewell(name: String): String = \"bye \" + name\n"
    }
}
