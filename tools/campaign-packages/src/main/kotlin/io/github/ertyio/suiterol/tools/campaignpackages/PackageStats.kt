// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

/** How many entities, typed links and free relations a package holds, read from its headers (packer report). */
internal object PackageStats {
    /** Header key -> what it is called in the report. */
    private val LINK_KEYS =
        linkedMapOf(
            "sobre" to "sobre (information about an entity)",
            "frecuenta" to "frecuenta",
            "conoce" to "conoce",
            "miembro_de" to "miembro_de",
            "clases" to "clases",
            "tiene" to "tiene",
            "actitudes" to "actitudes",
            "dentro_de" to "dentro_de",
            "opera_en" to "opera_en",
            "esta_en" to "esta_en",
            "especializacion_de" to "especializacion_de",
            "sabe" to "sabe (copies of common knowledge)",
            "relaciones" to "relaciones (free relations)",
        )
    private val KEY_LINE = Regex("^([a-z_]+):(.*)$")

    fun report(files: Map<String, String>): String =
        buildString {
            append("Entities per type:\n")
            for (folder in PackageFolder.entries) {
                val count = files.keys.count { it.startsWith(folder.folder + "/") && it.endsWith(".md") }
                append("  ")
                    .append(folder.folder)
                    .append(": ")
                    .append(count)
                    .append('\n')
            }
            val totals = LinkedHashMap<String, Int>()
            for ((path, text) in files) {
                if (path.contains('/')) countLinks(text, totals)
            }
            append("Links per kind:\n")
            for ((key, label) in LINK_KEYS) {
                append(
                    "  ",
                ).append(label).append(": ").append(totals[key] ?: 0).append('\n')
            }
        }

    private fun countLinks(
        text: String,
        totals: MutableMap<String, Int>,
    ) {
        val lines = text.split("\n")
        if (lines.firstOrNull() != "---") return
        val header = lines.drop(1).takeWhile { it != "---" }
        header.forEachIndexed { position, line ->
            val match = KEY_LINE.matchEntire(line) ?: return@forEachIndexed
            val key = match.groupValues[1]
            if (key in LINK_KEYS) {
                totals[key] = (totals[key] ?: 0) + itemsOf(match.groupValues[2].trim(), header.drop(position + 1))
            }
        }
    }

    private fun itemsOf(
        value: String,
        following: List<String>,
    ): Int =
        when {
            value.isEmpty() -> following.takeWhile { it.startsWith(" ") }.count { it.startsWith("  - ") }
            value == "[]" -> 0
            value.startsWith("[") -> value.count { it == ',' } + 1
            else -> 1
        }
}
