// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.buildlogic.licences

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.dsl.DependencyHandler
import org.gradle.api.artifacts.result.ResolvedArtifactResult
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.maven.MavenModule
import org.gradle.maven.MavenPomArtifact
import java.io.File

/** Resolved dependency graphs and the POMs of their modules. */
object DependencyGraphs {
    /** Every external module reachable from [root]. */
    fun modules(root: ResolvedComponentResult): Set<ModuleComponentIdentifier> {
        val seen = HashSet<ResolvedComponentResult>()
        val queue = ArrayDeque(listOf(root))
        while (queue.isNotEmpty()) {
            val component = queue.removeFirst()
            if (!seen.add(component)) continue
            component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { queue.add(it.selected) }
        }
        return seen.mapNotNull { it.id as? ModuleComponentIdentifier }.toSet()
    }

    fun key(id: ModuleComponentIdentifier) = "${id.group}:${id.module}:${id.version}"

    /**
     * `group:name:version` to the POM file, for [ids] and their parent POMs (licences are often declared only in
     * a parent). An artifact resolution query is used instead of a configuration, so that two versions of one
     * parent (for example cucumber-parent 5.7.0 and 5.8.0) are both fetched instead of conflict-resolved.
     */
    fun poms(
        dependencies: DependencyHandler,
        ids: Collection<String>,
    ): Map<String, File> {
        val files = linkedMapOf<String, File>()
        var pending = ids.distinct()
        repeat(MAX_PARENT_DEPTH) {
            val wanted = pending.filter { it !in files }
            if (wanted.isEmpty()) return@repeat
            val query = dependencies.createArtifactResolutionQuery()
            wanted.forEach {
                val (g, n, v) = it.split(":")
                query.forModule(g, n, v)
            }
            val result = query.withArtifacts(MavenModule::class.java, MavenPomArtifact::class.java).execute()
            val next = mutableListOf<String>()
            for (component in result.resolvedComponents) {
                val id = component.id as ModuleComponentIdentifier
                val file =
                    component
                        .getArtifacts(MavenPomArtifact::class.java)
                        .filterIsInstance<ResolvedArtifactResult>()
                        .firstOrNull()
                        ?.file ?: continue
                files[key(id)] = file
                PomLicences.parent(file)?.let { next += it }
            }
            pending = next.distinct()
        }
        return files
    }

    private const val MAX_PARENT_DEPTH = 8
}

/**
 * Fails when a dependency of the module has a licence outside the allowlists or an unknown licence (FR-015).
 * Runtime = `runtimeClasspath` of production modules; everything else = build/test.
 */
abstract class LicenceCheckTask : DefaultTask() {
    /** config/licences: allowlists and name mapping. */
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val rulesDir: DirectoryProperty

    @get:Input
    abstract val projectPath: Property<String>

    /** True for modules that only exist for tests: all their dependencies use the build/test allowlist. */
    @get:Input
    abstract val testOnlyModule: Property<Boolean>

    /** One line per dependency: scope, coordinates and the licences found. */
    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    @get:Internal
    abstract val runtimeGraph: Property<ResolvedComponentResult>

    @get:Internal
    abstract val testGraph: Property<ResolvedComponentResult>

    /** `group:name:version` to the POM file, for every external module of both graphs and their ancestors. */
    @get:Internal
    abstract val poms: MapProperty<String, File>

    @TaskAction
    fun check() {
        val rules = LicenceRules(rulesDir.get().asFile)
        val pomFiles = poms.get()

        // The licence of a module is the one in its POM or, when it has none, in the nearest ancestor POM that has.
        fun licencesOf(key: String): List<Pair<String?, String?>> {
            var current: String? = key
            val visited = HashSet<String>()
            while (current != null && visited.add(current)) {
                val file = pomFiles[current] ?: return emptyList()
                PomLicences.read(file).takeIf { it.isNotEmpty() }?.let { return it }
                current = PomLicences.parent(file)
            }
            return emptyList()
        }
        val runtime = if (testOnlyModule.get()) emptySet() else DependencyGraphs.modules(runtimeGraph.get())
        val all = linkedMapOf<ModuleComponentIdentifier, String>()
        DependencyGraphs.modules(testGraph.get()).forEach { all[it] = "testRuntimeClasspath" }
        runtime.forEach { all[it] = "runtimeClasspath" }
        val deps =
            all.map { (id, configuration) ->
                LicenceDep(
                    if (id in runtime) "runtime" else "buildTest",
                    id.group,
                    id.module,
                    id.version,
                    "${projectPath.get()}:$configuration",
                    licencesOf(DependencyGraphs.key(id)),
                )
            }
        reportFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(
                deps.sortedBy { it.id }.joinToString("\n", postfix = "\n") { d ->
                    "${d.scope}\t${d.id}:${d.version}\t" + d.licences.joinToString(" | ") { (n, u) -> n ?: u ?: "" }
                },
            )
        }
        rules.appliedExceptions(deps).forEach { logger.lifecycle("licence exception: $it") }
        val violations = rules.violations(deps)
        if (violations.isNotEmpty()) {
            throw GradleException("Licence check failed:\n" + violations.joinToString("\n") { "  - $it" })
        }
        logger.lifecycle(
            "Licence check: ${deps.size} external dependencies of ${projectPath.get()} are allowed (${runtime.size} runtime)",
        )
    }
}
