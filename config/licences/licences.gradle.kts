// SPDX-License-Identifier: AGPL-3.0-or-later

// Dependency licence check (FR-015, ADR-0008 and its amendment). Applied from the root build.
//  - `licenceCheck` is registered in every Kotlin/JVM module and wired into its `check`: it walks the resolved
//    runtimeClasspath and testRuntimeClasspath, reads the POM of every external module and applies the allowlists.
//  - `licenceFixtures` (root) proves that a disallowed and an unknown licence fail naming dependency and licence.
// Data: config/licences/{allowed,names}.json and config/licences/fixtures/. Nothing here uses the script object
// (top-level functions would break the configuration cache), so all logic lives in the classes below.
import groovy.json.JsonSlurper
import javax.xml.parsers.DocumentBuilderFactory
import org.gradle.maven.MavenModule
import org.gradle.maven.MavenPomArtifact
import org.w3c.dom.Element

/** One dependency as the checker sees it. [scope] is "runtime" or "buildTest". */
data class LicenceDep(
    val scope: String,
    val group: String,
    val name: String,
    val version: String,
    val where: String,
    val licences: List<Pair<String?, String?>>,
) {
    val id get() = "$group:$name"
}

class LicenceRules(private val dir: File) {
    private fun load(file: String): Map<*, *> = JsonSlurper().parse(File(dir, file)) as Map<*, *>

    private fun strings(value: Any?): Set<String> = (value as? List<*>)?.map { fold(it.toString()) }?.toSet() ?: emptySet()

    private val allowed = load("allowed.json")
    private val names = load("names.json")
    val runtime = strings(allowed["runtime"])
    val buildTest = runtime + strings(allowed["buildTestExtra"])
    private val nameMap = (names["names"] as Map<*, *>).entries.associate { it.key.toString().lowercase() to it.value.toString() }
    private val urlMap = (names["urls"] as Map<*, *>).entries.associate { it.key.toString().lowercase().trimEnd('/') to it.value.toString() }
    val exceptions: List<Map<*, *>> = (allowed["exceptions"] as? List<*>)?.map { it as Map<*, *> } ?: emptyList()

    /** "-only", "-or-later" and a trailing "+" are folded into the base id. */
    private fun fold(id: String) = id.trim().removeSuffix("-only").removeSuffix("-or-later").removeSuffix("+")

    /** SPDX ids look like Apache-2.0, LGPL-2.1-or-later, 0BSD: no spaces, at least one digit. */
    private fun looksLikeSpdx(s: String) = Regex("[A-Za-z0-9][A-Za-z0-9.+-]*").matches(s) && s.any { it.isDigit() }

    /** Alternatives (OR) of one licence entry, as SPDX ids; null for an alternative that cannot be identified. */
    private fun options(
        name: String?,
        url: String?,
    ): List<String?> {
        val raw = name?.trim().orEmpty()
        val byUrl = url?.trim()?.lowercase()?.trimEnd('/')?.let { urlMap[it] }
        if (byUrl != null) return listOf(fold(byUrl))
        nameMap[raw.lowercase()]?.let { return listOf(fold(it)) }
        if (raw.isEmpty()) return listOf(null)
        val parts = raw.trim('(', ')').split(Regex("\\s+OR\\s+")).map { it.trim().trim('(', ')') }
        return parts.map { part -> if (looksLikeSpdx(part)) fold(part) else null }
    }

    /** One message per violating dependency; empty when everything passes. */
    fun violations(deps: List<LicenceDep>): List<String> =
        deps.mapNotNull { dep ->
            val allowedSet = if (dep.scope == "runtime") runtime else buildTest
            // Several licence entries on one module are alternatives (Maven convention): one allowed option is enough.
            val found =
                dep.licences.map { (n, u) ->
                    val opts = options(n, u)
                    Triple(n ?: u ?: "", opts, opts.any { it != null && it in allowedSet })
                }
            val exception = exceptions.firstOrNull { it["dependency"] == dep.id }
            when {
                found.any { it.third } -> null
                exception != null -> null
                found.isEmpty() ->
                    "${dep.id}:${dep.version} [${dep.where}] has no licence declared (unknown licence; no licence found)"
                else -> {
                    val desc =
                        found.joinToString("; ") { (raw, opts, _) ->
                            if (opts.all { it == null }) {
                                "\"$raw\" (unknown licence)"
                            } else {
                                "\"$raw\" (${opts.joinToString(" OR ") { it ?: "unknown" }})"
                            }
                        }
                    val list = if (dep.scope == "runtime") "runtime" else "build/test"
                    "${dep.id}:${dep.version} [${dep.where}] has licence $desc, not allowed for $list dependencies"
                }
            }
        }

    fun check(
        deps: List<LicenceDep>,
        log: Logger,
    ) {
        exceptions.forEach { log.lifecycle("licence exception: ${it["dependency"]} - ${it["reason"]}") }
        val violations = violations(deps)
        if (violations.isNotEmpty()) {
            throw GradleException("Licence check failed:\n" + violations.joinToString("\n") { "  - $it" })
        }
    }
}

/** Licences and parent declared in a POM. */
class PomLicences {
    companion object {
        private fun root(pom: File): Element {
            val factory = DocumentBuilderFactory.newInstance()
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            return factory.newDocumentBuilder().parse(pom).documentElement
        }

        private fun children(
            e: Element,
            tag: String,
        ) = (0 until e.childNodes.length).map { e.childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }

        /** Licences declared directly in `project/licenses/license`: name and url of each. */
        fun read(pom: File): List<Pair<String?, String?>> =
            children(root(pom), "licenses").flatMap { ls ->
                children(ls, "license").map { l ->
                    children(l, "name").firstOrNull()?.textContent?.trim() to children(l, "url").firstOrNull()?.textContent?.trim()
                }
            }

        /** `group:artifact:version` of the parent POM, or null (no parent, or a version that is not a literal). */
        fun parent(pom: File): String? {
            val p = children(root(pom), "parent").firstOrNull() ?: return null
            val parts = listOf("groupId", "artifactId", "version").map { children(p, it).firstOrNull()?.textContent?.trim().orEmpty() }
            return parts.takeIf { l -> l.none { it.isEmpty() || '$' in it } }?.joinToString(":")
        }
    }
}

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

    private fun modules(root: ResolvedComponentResult): Set<ModuleComponentIdentifier> {
        val seen = HashSet<ResolvedComponentResult>()
        val queue = ArrayDeque(listOf(root))
        while (queue.isNotEmpty()) {
            val component = queue.removeFirst()
            if (!seen.add(component)) continue
            component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { queue.add(it.selected) }
        }
        return seen.mapNotNull { it.id as? ModuleComponentIdentifier }.toSet()
    }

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
        val runtime = if (testOnlyModule.get()) emptySet() else modules(runtimeGraph.get())
        val all = linkedMapOf<ModuleComponentIdentifier, String>()
        modules(testGraph.get()).forEach { all[it] = "testRuntimeClasspath" }
        runtime.forEach { all[it] = "runtimeClasspath" }
        val deps =
            all.map { (id, configuration) ->
                LicenceDep(
                    if (id in runtime) "runtime" else "buildTest",
                    id.group,
                    id.module,
                    id.version,
                    "${projectPath.get()}:$configuration",
                    licencesOf(id.toString()),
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
        rules.check(deps, logger)
        logger.lifecycle("Licence check: ${deps.size} external dependencies of ${projectPath.get()} are allowed (${runtime.size} runtime)")
    }
}

abstract class LicenceFixturesTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val rulesDir: DirectoryProperty

    @TaskAction
    fun run() {
        val dir = rulesDir.get().asFile
        val rules = LicenceRules(dir)
        val problems = mutableListOf<String>()
        dir.resolve("fixtures").listFiles { f -> f.name.endsWith(".json") }!!.sortedBy { it.name }.forEach { file ->
            val json = JsonSlurper().parse(file) as Map<*, *>
            val expectFailure = json["expectFailure"] == true
            val mustMention = (json["mustMention"] as? List<*>)?.map { it.toString() } ?: emptyList()
            val deps =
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
            val message =
                try {
                    rules.check(deps, logger)
                    null
                } catch (e: GradleException) {
                    e.message.orEmpty()
                }
            when {
                !expectFailure && message != null -> problems += "${file.name}: expected to pass but failed: $message"
                expectFailure && message == null -> problems += "${file.name}: expected the check to fail but it passed"
                expectFailure -> {
                    val missing = mustMention.filter { it !in message!! }
                    if (missing.isNotEmpty()) problems += "${file.name}: failure message does not mention $missing: $message"
                }
            }
            logger.lifecycle("licence fixture ${file.name}: ${if (expectFailure) "fails as expected" else "passes as expected"}")
        }
        if (problems.isNotEmpty()) throw GradleException("Licence fixtures failed:\n" + problems.joinToString("\n") { "  - $it" })
    }
}

// --- wiring -----------------------------------------------------------------------------------

val licenceRulesDir = rootProject.layout.projectDirectory.dir("config/licences")

val licenceFixtures =
    tasks.register<LicenceFixturesTask>("licenceFixtures") {
        group = "verification"
        description = "Checks that a disallowed and an unknown licence fail the licence check, naming dependency and licence."
        rulesDir.set(licenceRulesDir)
    }

tasks.named("check") { dependsOn(licenceFixtures) }

subprojects {
    val module = this
    module.plugins.withId("org.jetbrains.kotlin.jvm") {
        val runtimeRoot = module.configurations.named("runtimeClasspath").flatMap { it.incoming.resolutionResult.rootComponent }
        val testRoot = module.configurations.named("testRuntimeClasspath").flatMap { it.incoming.resolutionResult.rootComponent }
        fun modulesOf(root: Provider<ResolvedComponentResult>) =
            root.map { rootComponent ->
                val seen = HashSet<ResolvedComponentResult>()
                val queue = ArrayDeque(listOf(rootComponent))
                while (queue.isNotEmpty()) {
                    val component = queue.removeFirst()
                    if (!seen.add(component)) continue
                    component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach { queue.add(it.selected) }
                }
                seen.mapNotNull { it.id as? ModuleComponentIdentifier }.map { "${it.group}:${it.module}:${it.version}" }
            }

        // The POM of every module of both graphs and of its ancestors (licences are often declared only in a parent).
        // An artifact resolution query is used instead of a configuration, so that two versions of one parent
        // (for example cucumber-parent 5.7.0 and 5.8.0) are both fetched instead of conflict-resolved.
        val dependencyHandler = module.dependencies
        val pomFiles =
            modulesOf(runtimeRoot).zip(modulesOf(testRoot)) { a, b -> (a + b).distinct() }.map { ids ->
                val files = linkedMapOf<String, File>()
                var pending = ids
                repeat(8) {
                    val wanted = pending.filter { it !in files }
                    if (wanted.isEmpty()) return@repeat
                    val query = dependencyHandler.createArtifactResolutionQuery()
                    wanted.forEach {
                        val (g, n, v) = it.split(":")
                        query.forModule(g, n, v)
                    }
                    val result = query.withArtifacts(MavenModule::class.java, MavenPomArtifact::class.java).execute()
                    val next = mutableListOf<String>()
                    for (component in result.resolvedComponents) {
                        val id = component.id as ModuleComponentIdentifier
                        val file =
                            component.getArtifacts(MavenPomArtifact::class.java).filterIsInstance<ResolvedArtifactResult>()
                                .firstOrNull()?.file ?: continue
                        files["${id.group}:${id.module}:${id.version}"] = file
                        PomLicences.parent(file)?.let { next += it }
                    }
                    pending = next.distinct()
                }
                files.toMap()
            }

        val licenceCheck =
            module.tasks.register<LicenceCheckTask>("licenceCheck") {
                group = "verification"
                description = "Fails when a dependency has a licence outside the allowlist or an unknown licence (FR-015)."
                rulesDir.set(licenceRulesDir)
                projectPath.set(module.path)
                reportFile.set(module.layout.buildDirectory.file("reports/licences/licences.tsv"))
                // The graphs are not declared as inputs (they are not hashable): always run, it is cheap.
                outputs.upToDateWhen { false }
                testOnlyModule.set(module.path.startsWith(":tests"))
                runtimeGraph.set(runtimeRoot)
                testGraph.set(testRoot)
                poms.set(pomFiles)
            }
        module.tasks.named("check") { dependsOn(licenceCheck) }
    }
}
