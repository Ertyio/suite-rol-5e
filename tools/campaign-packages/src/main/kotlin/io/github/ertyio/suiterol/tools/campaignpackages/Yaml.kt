// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

// The YAML subset a package header uses: plain scalars when they are safe, double quotes otherwise.

internal object Yaml {
    private val PLAIN = Regex("^[\\p{L}\\p{N}][\\p{L}\\p{N} ._/()-]*[\\p{L}\\p{N})]$")
    private val RESERVED = setOf("true", "false", "yes", "no", "on", "off", "null", "y", "n")

    /** A text as a YAML value: bare when it cannot be mistaken for something else, quoted when it can. */
    fun scalar(text: String): String {
        val bare = PLAIN.matches(text) && text.lowercase() !in RESERVED && text.toDoubleOrNull() == null
        return if (bare) text else "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }

    fun list(items: List<String>): String = items.joinToString(", ", "[", "]") { scalar(it) }

    /** `key:` followed by one block entry per element of [entries]; each entry is a list of `field to value`. */
    fun entries(
        out: StringBuilder,
        key: String,
        entries: List<List<Pair<String, String>>>,
    ) {
        if (entries.isEmpty()) return
        out.append(key).append(":\n")
        for (entry in entries) {
            entry.forEachIndexed { position, (field, value) ->
                out
                    .append(if (position == 0) "  - " else "    ")
                    .append(field)
                    .append(": ")
                    .append(value)
                    .append('\n')
            }
        }
    }
}
