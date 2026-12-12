// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.architecture

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

private const val LINKS = "features/links/src/main/kotlin/io/github/ertyio/suiterol/features/links"
private const val KNOWLEDGE = "features/knowledge/src/main/kotlin/io/github/ertyio/suiterol/features/knowledge"
private const val REST = "adapters/rest/src/main/kotlin/io/github/ertyio/suiterol/rest"

/**
 * The exempt rules of spec 015 FR-004: production files outside the owning features and the wiring files that may name
 * `EntityType` values. One line each: path from the repository root, then the reason. Adding a file needs the
 * owner's approval (FR-004); a listed file that no longer names a type fails too.
 */
val ENTITY_TYPE_EXEMPT_FILES: Map<String, String> =
    listOf(
        "$LINKS/domain/TypedRelation.kt" to
            "link-kind admission: the ends each typed link accepts",
        "$LINKS/application/LinksPortingKeys.kt" to
            "link-kind admission: the package keys of each typed link",
        "$LINKS/application/LinksChecks.kt" to
            "link checks: a class holder is a PC or an NPC",
        "$LINKS/application/LinkUseCases.kt" to
            "the ends of each typed link: the references its use cases build",
        "$LINKS/application/AboutUseCases.kt" to
            "the ends of each typed link: the information item of an about link",
        "$LINKS/application/MembershipUseCases.kt" to
            "the ends of each typed link: NPCs before PCs among the members",
        "$LINKS/application/RelationRowUseCases.kt" to
            "the location hierarchy: Dentro de and Contiene",
        "$LINKS/application/CharacterUseCases.kt" to
            "rules that only a PC or an NPC satisfies: character class; class holders are PCs",
        "$LINKS/application/HighlightUseCases.kt" to
            "rules that only a PC satisfies: highlights",
        "$LINKS/application/LinksPorting.kt" to
            "rules that only a PC satisfies: the holders of the highlights in a package",
        "$LINKS/application/MentionUseCases.kt" to
            "default value of a mention lookup: the reference of an entity that is not found",
        "$LINKS/application/FreeRelationUseCases.kt" to
            "default value of a free-relation lookup: the reference of an entity that is not found",
        "$KNOWLEDGE/application/KnowledgeUseCases.kt" to
            "rules that only a PC satisfies: what a PC knows",
        "$KNOWLEDGE/application/KnowledgePorting.kt" to
            "rules that only a PC satisfies: knowledge copies; the type stored for the copy of a deleted source",
        "$REST/CharacterRoutes.kt" to
            "rules that only a PC or an NPC satisfies: the character class and roles routes, once for each",
    ).toMap()

private const val ENTITY_GRAPH_PACKAGE = "$ROOT_PACKAGE.core.entitygraph"
private const val WIRING_PACKAGE = "$ROOT_PACKAGE.api.types"

// The files of `core/entity-graph` that define the values and the link kinds over them.
private val ENTITY_GRAPH_FILES = setOf("EntityType.kt", "LinkKind.kt")

private val QUALIFIED_VALUE = Regex("""\bEntityType\.([A-Z][A-Z0-9_]*)\b""")
private val IMPORTED_VALUE = Regex("""^${Regex.escape(ENTITY_GRAPH_PACKAGE)}\.EntityType\.([A-Z][A-Z0-9_]*|\*)$""")
private val COMMENTS = Regex("""/\*[\s\S]*?\*/|//[^\n]*""")

/** The `EntityType` values that [this] names, qualified or imported; `*` for a star import. Comments do not count. */
internal fun KoFileDeclaration.namedEntityTypes(): Set<String> =
    QUALIFIED_VALUE.findAll(text.replace(COMMENTS, "")).map { it.groupValues[1] }.toSet() +
        imports.mapNotNull { IMPORTED_VALUE.find(it.name)?.groupValues?.get(1) }

private fun KoFileDeclaration.pkgName(): String = packagee?.name.orEmpty()

// A parent is matched by its name without type arguments (`EntityTypeWiring<NpcUseCases>`).
private fun KoFileDeclaration.declaresParent(parent: String): Boolean =
    (classes(includeNested = true).flatMap { it.parents() } + objects(includeNested = true).flatMap { it.parents() })
        .any { it.name.substringBefore('<').trim() == parent }

private fun KoFileDeclaration.featureName(): String? =
    pkgName()
        .takeIf { it.startsWith("$ROOT_PACKAGE.features.") }
        ?.removePrefix("$ROOT_PACKAGE.features.")
        ?.substringBefore('.')

/** The path of [this] from the repository root, with `/` separators. */
internal fun KoFileDeclaration.repoPath(): String =
    path
        .replace('\\', '/')
        .removePrefix(
            System
                .getProperty("suiterol.repoRoot")
                .orEmpty()
                .replace('\\', '/') + "/",
        )

private fun Set<String>.listed(): String = sorted().joinToString()

/** Null when an owning feature names one type in all its files; else the violation of [file]. */
private fun Set<String>.ownerViolation(
    file: KoFileDeclaration,
    feature: String,
): String? =
    if (size == 1 && "*" !in this) {
        null
    } else {
        "${file.path}: feature '$feature' names more than its own entity type (${listed()})"
    }

/**
 * Outside `EntityType.kt` and `LinkKind.kt`, the exempt files, the owning features (those with an
 * `EntityTypeDefinition`, so a new type does not touch this rule) and the wiring files, no production file names an
 * `EntityType` value. An owning feature names only one type in all its files, its own; a wiring file (one that
 * declares an `EntityTypeWiring`) names only the type it wires (spec 015 FR-004, FR-005).
 */
val entityTypeNamedOnlyWhereAllowed: Rule = { scope: KoScope ->
    val checked =
        scope.files.filterNot {
            (it.pkgName() == ENTITY_GRAPH_PACKAGE && it.nameWithExtension in ENTITY_GRAPH_FILES) ||
                it.repoPath() in ENTITY_TYPE_EXEMPT_FILES
        }
    val owners = checked.filter { it.declaresParent("EntityTypeDefinition") }.mapNotNull { it.featureName() }.toSet()
    // Every type each owning feature names, over all its files: more than one means one is not its own.
    val namedByOwner =
        checked
            .filter { it.featureName() in owners }
            .groupBy { it.featureName().orEmpty() }
            .mapValues { (_, files) -> files.flatMap { it.namedEntityTypes() }.toSet() }
    checked.mapNotNull { file ->
        val named = file.namedEntityTypes()
        val feature = file.featureName()
        val wiring = file.pkgName() == WIRING_PACKAGE && file.declaresParent("EntityTypeWiring")
        when {
            named.isEmpty() -> null
            feature in owners -> namedByOwner.getValue(feature.orEmpty()).ownerViolation(file, feature.orEmpty())
            wiring && named.size == 1 && "*" !in named -> null
            wiring -> "${file.path}: a wiring file names more than the type it wires (${named.listed()})"
            else -> "${file.path}: names entity types outside the places of FR-004 (${named.listed()})"
        }
    }
}
