// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search.application

/** Port: converts Markdown text into the plain text that the search index stores. */
fun interface PlainText {
    /** The plain text of [markdown]: no formatting marks, with every line break kept. */
    fun convert(markdown: String): String
}
