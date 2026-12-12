// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.architecture

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

/** Package root of the whole code base (ADR-0002). */
const val ROOT_PACKAGE = "io.github.ertyio.suiterol"

private const val FEATURES_PREFIX = "$ROOT_PACKAGE.features."

/**
 * Imports that `domain` and `application` code may use besides the Kotlin stdlib, `kotlinx.*`,
 * `core` packages and their own feature (TD-08). Keep this list explicit and short.
 * Empty: ids use `kotlin.uuid.Uuid` (UUIDv7), not `java.util.UUID` (owner decision, 2026-12-03).
 */
val ALLOWED_IMPORT_EXCEPTIONS: List<String> = emptyList()

private val STDLIB_PREFIXES = listOf("kotlin.", "kotlinx.")
private val SQL_PREFIXES = listOf("app.cash.sqldelight", "java.sql", "javax.sql", "org.sqlite")
private val FORBIDDEN_NAMES = setOf("common", "shared", "utils", "helpers", "misc")

// Package = module path with hyphens removed (plan §8): adapters/persistence-sqlite -> adapters.persistencesqlite
private const val PERSISTENCE_PACKAGE = "$ROOT_PACKAGE.adapters.persistencesqlite"

/** A rule maps a scope to its violations (empty list means the rule holds). */
typealias Rule = (KoScope) -> List<String>

private fun KoFileDeclaration.pkg(): String = packagee?.name.orEmpty()

private fun KoFileDeclaration.imported(): List<String> = imports.map { it.name }

private fun String.segments(): List<String> = split('.')

/** The feature name of a package under `features.<feature>`, or null. */
private fun featureOf(pkg: String): String? =
    if (pkg.startsWith(FEATURES_PREFIX)) pkg.removePrefix(FEATURES_PREFIX).substringBefore('.') else null

private fun layerOf(pkg: String): String? =
    featureOf(pkg)?.let { feature -> pkg.removePrefix("$FEATURES_PREFIX$feature.").substringBefore('.') }

/** A feature never imports another feature (ADR-0002). */
val featureDoesNotImportAnotherFeature: Rule = { scope ->
    scope.files.flatMap { file ->
        val own = featureOf(file.pkg())
        file.imported().mapNotNull { import ->
            val other = featureOf(import)
            if (own != null && other != null && other != own) {
                "${file.path}: feature '$own' imports feature '$other' ($import)"
            } else {
                null
            }
        }
    }
}

/** A feature's `domain` never imports its `application` (Clean layers, TD-07). */
val domainDoesNotImportApplication: Rule = { scope ->
    scope.files.flatMap { file ->
        val own = featureOf(file.pkg())
        val inDomain = own != null && layerOf(file.pkg()) == "domain"
        file.imported().mapNotNull { import ->
            if (inDomain && featureOf(import) == own && layerOf(import) == "application") {
                "${file.path}: domain of '$own' imports its application ($import)"
            } else {
                null
            }
        }
    }
}

private fun isLayerPackage(pkg: String): Boolean =
    pkg.startsWith("$ROOT_PACKAGE.") && pkg.segments().any { it == "domain" || it == "application" }

private fun isAllowedLayerImport(
    file: KoFileDeclaration,
    import: String,
): Boolean {
    val own = featureOf(file.pkg())
    return STDLIB_PREFIXES.any { import.startsWith(it) } ||
        ALLOWED_IMPORT_EXCEPTIONS.any { import == it || import.startsWith("$it.") } ||
        import.startsWith("$ROOT_PACKAGE.core.") ||
        (own != null && import.startsWith("$FEATURES_PREFIX$own."))
}

/** `domain`/`application` import only stdlib, `kotlinx.*`, core, their own feature and the exceptions (TD-08). */
val layersImportOnlyAllowed: Rule = { scope ->
    scope.files.filter { isLayerPackage(it.pkg()) }.flatMap { file ->
        file
            .imported()
            .filterNot { isAllowedLayerImport(file, it) }
            .map { "${file.path}: domain/application imports a disallowed dependency ($it)" }
    }
}

/** Only `adapters/persistence-sqlite` may import SQLDelight or SQL drivers (ADR-0010). */
val onlyPersistenceAdapterImportsSql: Rule = { scope ->
    scope.files.filterNot { it.pkg().startsWith(PERSISTENCE_PACKAGE) }.flatMap { file ->
        file
            .imported()
            .filter { import -> SQL_PREFIXES.any { import == it || import.startsWith("$it.") } }
            .map { "${file.path}: imports SQL/SQLDelight outside adapters/persistence-sqlite ($it)" }
    }
}

/** No package or directory is named `common`, `shared`, `utils`, `helpers` or `misc` (CLAUDE.md). */
val noForbiddenNames: Rule = { scope ->
    scope.files.flatMap { file ->
        val inPackage = file.pkg().segments().filter { it in FORBIDDEN_NAMES }
        val relative = file.path.removePrefix(System.getProperty("suiterol.repoRoot").orEmpty())
        val inPath = relative.split('/', '\\').filter { it in FORBIDDEN_NAMES }
        (inPackage + inPath).distinct().map { "${file.path}: forbidden name '$it'" }
    }
}

/** Every rule, by name; applied to the production scope and to one violating fixture each. */
val ALL_RULES: Map<String, Rule> =
    mapOf(
        "feature-imports-feature" to featureDoesNotImportAnotherFeature,
        "domain-imports-application" to domainDoesNotImportApplication,
        "layer-imports-disallowed" to layersImportOnlyAllowed,
        "sql-outside-persistence" to onlyPersistenceAdapterImportsSql,
        "forbidden-names" to noForbiddenNames,
        "entity-type-named-outside" to entityTypeNamedOnlyWhereAllowed,
    )
