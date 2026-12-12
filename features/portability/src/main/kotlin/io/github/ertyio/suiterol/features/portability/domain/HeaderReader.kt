// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("ComplexCondition", "CyclomaticComplexMethod", "TooManyFunctions")

package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Finds what a header value written in a file points at (spec 013 FR-018). */
interface ReferenceResolver {
    /** The entity named by [text] (a path from the root, a path relative to [from], or an id), or null. */
    fun entity(
        text: String,
        from: String,
    ): EntityRef?

    /** The image named by [text] (a path or an id), or null. */
    fun image(
        text: String,
        from: String,
    ): Uuid?
}

/**
 * Checks the shape of a header against the declared keys and turns it into [PortableValue]s (spec 013 plan 2.3):
 * kinds, required keys, allowed values and unknown keys, and resolves the references. Every problem goes to [sink] as
 * an issue of the file [path]; what cannot be resolved is left out with a warning.
 */
class HeaderReader(
    private val path: String,
    private val sink: IssueSink,
    private val resolver: ReferenceResolver,
    private val tipoOf: (EntityType) -> String,
) {
    /** The line of the key whose list is being read, or null: where the problems of its references are placed. */
    private var anchor: Int? = null

    /** The result of one value: [value] when it could be read; [failed] when an error was recorded for it. */
    private class Outcome(
        val value: PortableValue?,
        val failed: Boolean = false,
    )

    /**
     * The values of [map] by declared key, skipping the keys in [skip]; keys not declared are warnings, except those
     * in [misplaced] (key to message), which are errors: a key that only some types may hold (spec 016 FR-022).
     */
    fun read(
        keys: List<PortableKey>,
        map: YamlMap,
        skip: Set<String> = emptySet(),
        misplaced: Map<String, String> = emptyMap(),
    ): Map<String, PortableValue> {
        val byName = keys.associateBy { it.name }
        val result = LinkedHashMap<String, PortableValue>()
        val failed = HashSet<String>()
        for (entry in map.entries) {
            if (entry.key in skip) continue
            val key = byName[entry.key]
            if (key == null) {
                val message = misplaced[entry.key]
                if (message != null) {
                    sink.error(path, entry.keyLine, message)
                } else {
                    sink.warning(path, entry.keyLine, "la clave «${entry.key}» no existe en el formato; se ignora")
                }
            } else if (!isEmpty(entry.value)) {
                // The references of a list are reported at the line of its key, as of a list written in one line.
                anchor = if (key.kind == PortableKind.REFERENCE_LIST) entry.keyLine else null
                val outcome = convert(key, entry.value)
                anchor = null
                outcome.value?.let { result[key.name] = it }
                if (outcome.failed) failed += key.name
            }
        }
        for (key in keys) {
            if (key.required && key.name !in result && key.name !in failed) {
                sink.error(path, null, "falta la clave «${key.name}»")
            }
        }
        return result
    }

    private fun isEmpty(node: YamlNode): Boolean =
        when (node) {
            is YamlScalar -> node.isNull
            is YamlList -> node.items.isEmpty()
            is YamlMap -> node.entries.isEmpty()
        }

    private fun convert(
        key: PortableKey,
        node: YamlNode,
    ): Outcome =
        when (key.kind) {
            PortableKind.TEXT, PortableKind.LONG_TEXT -> {
                scalar(
                    key,
                    node,
                ) { Outcome(PortableValue.Text(it.text, node.line)) }
            }

            PortableKind.FLAG -> {
                scalar(key, node) { flag(key, it) }
            }

            PortableKind.MOMENT -> {
                scalar(key, node) { moment(key, it) }
            }

            PortableKind.CHOICE -> {
                scalar(key, node) { choice(key, it) }
            }

            PortableKind.REFERENCE -> {
                scalar(key, node) { reference(key, it) }
            }

            PortableKind.IMAGE -> {
                scalar(key, node) { image(key, it) }
            }

            PortableKind.TEXT_LIST -> {
                list(node) { item -> scalar(key, item) { s -> Outcome(PortableValue.Text(s.text, s.line)) } }
            }

            PortableKind.REFERENCE_LIST -> {
                list(node) { item -> referenceItem(key, item) }
            }

            PortableKind.ENTRY_LIST -> {
                list(node) { item -> entryItem(key, item) }
            }
        }

    /** A scalar value: [build] reads it and reports its own problems. */
    private fun scalar(
        key: PortableKey,
        node: YamlNode,
        build: (YamlScalar) -> Outcome,
    ): Outcome {
        if (node !is YamlScalar) {
            sink.error(path, node.line, "«${key.name}» debe ser un texto, no una lista ni un grupo de claves")
            return Outcome(null, failed = true)
        }
        return build(node)
    }

    private fun list(
        node: YamlNode,
        item: (YamlNode) -> Outcome,
    ): Outcome {
        val nodes = if (node is YamlList) node.items else listOf(node)
        val outcomes = nodes.filterNot { isEmpty(it) }.map(item)
        val values = outcomes.mapNotNull { it.value }
        val failed = outcomes.any { it.failed }
        return Outcome(if (values.isEmpty()) null else PortableValue.Items(values, node.line), failed)
    }

    private fun flag(
        key: PortableKey,
        node: YamlScalar,
    ): Outcome =
        when (node.text.trim().lowercase()) {
            "true" -> Outcome(PortableValue.Flag(true, node.line))
            "false" -> Outcome(PortableValue.Flag(false, node.line))
            else -> fail(node, "«${key.name}» debe ser true o false, no «${node.text}»")
        }

    private fun moment(
        key: PortableKey,
        node: YamlScalar,
    ): Outcome {
        val instant = runCatching { Instant.parse(node.text.trim()) }.getOrNull()
        return if (instant != null) {
            Outcome(PortableValue.Moment(instant, node.line))
        } else {
            fail(
                node,
                "«${key.name}» no es una fecha ISO 8601 en UTC (por ejemplo 2026-12-08T10:00:00Z): «${node.text}»",
            )
        }
    }

    private fun choice(
        key: PortableKey,
        node: YamlScalar,
    ): Outcome =
        if (node.text in key.choices) {
            Outcome(PortableValue.Text(node.text, node.line))
        } else {
            fail(node, "«${key.name}» no admite «${node.text}». Valores: ${key.choices.joinToString(", ")}")
        }

    private fun reference(
        key: PortableKey,
        node: YamlScalar,
    ): Outcome {
        val ref = resolver.entity(node.text.trim(), path)
        return when {
            ref == null -> {
                sink.warning(path, anchor ?: node.line, "no existe «${node.text}»; no se crea el vínculo")
                Outcome(null)
            }

            key.targets.isNotEmpty() && ref.type !in key.targets -> {
                val allowed = key.targets.joinToString(", ") { tipoOf(it) }
                val actual = tipoOf(ref.type)
                fail(node, "«${key.name}» no admite «${node.text}»: es de tipo «$actual». Tipos: $allowed")
            }

            else -> {
                Outcome(PortableValue.Reference(ref, anchor ?: node.line))
            }
        }
    }

    private fun image(
        key: PortableKey,
        node: YamlScalar,
    ): Outcome {
        val id = resolver.image(node.text.trim(), path)
        if (id ==
            null
        ) {
            sink.warning(path, node.line, "no existe «${node.text}»; se deja fuera la imagen de «${key.name}»")
        }
        return Outcome(id?.let { PortableValue.Image(it, node.line) })
    }

    private fun referenceItem(
        key: PortableKey,
        node: YamlNode,
    ): Outcome =
        if (node is YamlMap) {
            entry(key, node)
        } else {
            scalar(key, node) { reference(key, it) }
        }

    private fun entryItem(
        key: PortableKey,
        node: YamlNode,
    ): Outcome {
        if (node !is YamlMap) {
            sink.error(path, node.line, "«${key.name}» debe ser una lista de entradas con sus claves")
            return Outcome(null, failed = true)
        }
        return entry(key, node)
    }

    /** An entry of [key]: dropped, with the warning of the missing reference, when its first reference is absent. */
    private fun entry(
        key: PortableKey,
        node: YamlMap,
    ): Outcome {
        val fields = key.entry
        val first = fields.firstOrNull()
        val values = LinkedHashMap<String, PortableValue>()
        var failed = false
        var dropped = false
        for (entry in node.entries) {
            val field = fields.firstOrNull { it.name == entry.key }
            if (field == null) {
                sink.warning(path, entry.keyLine, "la clave «${entry.key}» no existe en el formato; se ignora")
            } else if (!isEmpty(entry.value)) {
                val outcome = convert(field, entry.value)
                outcome.value?.let { values[field.name] = it }
                failed = failed || outcome.failed
                dropped = dropped || (outcome.value == null && !outcome.failed && (field.required || field == first))
            }
        }
        for (field in fields) {
            if (field.required && field.name !in values && !failed && !dropped) {
                sink.error(path, node.line, "falta la clave «${field.name}» en «${key.name}»")
                failed = true
            }
        }
        return if (dropped ||
            failed
        ) {
            Outcome(null, failed)
        } else {
            Outcome(PortableValue.Entry(values, anchor ?: node.line))
        }
    }

    private fun fail(
        node: YamlScalar,
        message: String,
    ): Outcome {
        sink.error(path, node.line, message)
        return Outcome(null, failed = true)
    }
}
