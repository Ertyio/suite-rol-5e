// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

/** Writes the file of an entity: the header in the keys of `format/v2/FORMATO.md`, then its sections (`\n` ends). */
internal object EntityRenderer {
    fun render(e: GenEntity): String =
        buildString {
            append("---\n")
            header(e)
            append("---\n\n")
            append(body(e))
            append('\n')
        }

    private fun StringBuilder.header(e: GenEntity) {
        line("id", e.id)
        line("tipo", e.folder.type)
        line(if (e.folder == PackageFolder.INFORMACION) "titulo" else "nombre", Yaml.scalar(e.name))
        e.distinctive?.let { line("distintivo", Yaml.scalar(it)) }
        e.extras.forEach { (key, value) -> line(key, value) }
        if (e.roles.isNotEmpty()) line("roles", Yaml.list(e.roles))
        if (e.kinds.isNotEmpty()) line("tipos", Yaml.list(e.kinds))
        e.parent?.let { line("dentro_de", Yaml.scalar(it.path)) }
        if (e.draft) line("borrador", "true")
        if (e.rumor) line("rumor", "true")
        for ((key, links) in e.links) Yaml.entries(this, key, links.map(::linkFields))
        Yaml.entries(this, "relaciones", e.relations.map(::relationFields))
        Yaml.entries(this, "sabe", e.copies.map(::copyFields))
        e.knowledgeModified?.let { line("conocimiento_comun_modificado", it) }
        line("creado", e.stamp.created)
        line("modificado", e.stamp.modified)
    }

    private fun StringBuilder.line(
        key: String,
        value: String,
    ) {
        append(key).append(": ").append(value).append('\n')
    }

    private fun linkFields(link: GenLink): List<Pair<String, String>> =
        listOf("id" to link.id, link.targetKey to Yaml.scalar(link.target.path)) + link.fields +
            highlighted(link.highlightedBy)

    private fun highlighted(by: List<GenEntity>): List<Pair<String, String>> =
        if (by.isEmpty()) emptyList() else listOf("destacada_por" to Yaml.list(by.map { it.path }))

    private fun relationFields(r: GenRelation): List<Pair<String, String>> =
        listOfNotNull(
            "id" to r.id,
            "destino" to Yaml.scalar(r.target.path),
            "etiqueta" to Yaml.scalar(r.text.label),
            r.text.inverse?.let { "etiqueta_inversa" to Yaml.scalar(it) },
            r.text.categories
                .takeIf { it.isNotEmpty() }
                ?.let { "categorias" to Yaml.list(it) },
            r.state.validity?.let { "vigencia" to it },
            if (r.state.draft) "borrador" to "true" else null,
            if (r.state.highlighted) "destacada" to "true" else null,
            r.text.description?.let { "descripcion" to Yaml.scalar(it) },
        ) + highlighted(r.highlightedBy) + listOf("creado" to r.stamp.created, "modificado" to r.stamp.modified)

    private fun copyFields(copy: GenCopy): List<Pair<String, String>> =
        listOf(
            "origen" to Yaml.scalar(copy.source.path),
            "nombre_origen" to Yaml.scalar(copy.source.name),
            "copiado" to copy.copiedAt,
        )

    private fun body(e: GenEntity): String {
        val sections =
            e.sections
                .map { (heading, text) ->
                    if (heading.isEmpty()) text else "## $heading\n\n$text"
                }.toMutableList()
        if (e.copies.isNotEmpty()) {
            val blocks =
                e.copies.map {
                    val link = "[${it.source.name}](${Mentions.destination(e.path, it.source.path)})"
                    "### $link\n\n${it.text}"
                }
            sections += ("## $KNOWS\n\n" + blocks.joinToString("\n\n"))
        }
        return sections.joinToString("\n\n")
    }
}
