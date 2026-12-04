// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.buildlogic.licences

import groovy.json.JsonSlurper
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

// Dependency licence rules (FR-015, ADR-0008 and its amendment). Data: config/licences/{allowed,names}.json.
// Moved from config/licences/licences.gradle.kts (T09) into build-logic (owner decision C02, 2026-12-03).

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

class LicenceRules(
    private val dir: File,
) {
    private fun load(file: String): Map<*, *> = JsonSlurper().parse(File(dir, file)) as Map<*, *>

    private fun strings(value: Any?): Set<String> = (value as? List<*>)?.map { fold(it.toString()) }?.toSet() ?: emptySet()

    private val allowed = load("allowed.json")
    private val names = load("names.json")
    val runtime = strings(allowed["runtime"])
    val buildTest = runtime + strings(allowed["buildTestExtra"])
    private val nameMap =
        (names["names"] as Map<*, *>).entries.associate { it.key.toString().lowercase() to it.value.toString() }
    private val urlMap =
        (names["urls"] as Map<*, *>).entries.associate { it.key.toString().lowercase().trimEnd('/') to it.value.toString() }

    /** Per-dependency exceptions; they apply to build/test dependencies only (owner decision C02). */
    val exceptions: List<Map<*, *>> = (allowed["exceptions"] as? List<*>)?.map { it as Map<*, *> } ?: emptyList()

    /** "-only", "-or-later" and a trailing "+" are folded into the base id. */
    private fun fold(id: String) =
        id
            .trim()
            .removeSuffix("-only")
            .removeSuffix("-or-later")
            .removeSuffix("+")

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

    private fun exceptionFor(dep: LicenceDep) =
        if (dep.scope == "runtime") null else exceptions.firstOrNull { it["dependency"] == dep.id }

    /** Exceptions that let a build/test dependency pass, as "dependency - reason" lines. */
    fun appliedExceptions(deps: List<LicenceDep>): List<String> =
        deps.filter { !passes(it) }.mapNotNull { dep -> exceptionFor(dep)?.let { "${dep.id}:${dep.version} - ${it["reason"]}" } }

    private fun passes(dep: LicenceDep): Boolean {
        val allowedSet = if (dep.scope == "runtime") runtime else buildTest
        // Several licence entries on one module are alternatives (Maven convention): one allowed option is enough.
        return dep.licences.any { (n, u) -> options(n, u).any { it != null && it in allowedSet } }
    }

    /** One message per violating dependency; empty when everything passes. */
    fun violations(deps: List<LicenceDep>): List<String> =
        deps.mapNotNull { dep ->
            when {
                passes(dep) -> null
                exceptionFor(dep) != null -> null
                dep.licences.isEmpty() ->
                    "${dep.id}:${dep.version} [${dep.where}] has no licence declared (unknown licence; no licence found)"
                else -> {
                    val desc =
                        dep.licences.joinToString("; ") { (n, u) ->
                            val raw = n ?: u ?: ""
                            val opts = options(n, u)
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
}

/** Licences and parent declared in a POM. */
object PomLicences {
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
