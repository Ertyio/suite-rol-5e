// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Dado

/** Steps of `portability/format-v2.feature` that edit the package to import (spec 014 FR-024). */
class PackageV2Steps {
    /** A line of [times] copies of [letter] ends the file: its last section grows by that many characters. */
    @Dado("que al final del fichero {string} del paquete a importar añado una línea de {int} veces la letra {string}")
    fun addLongLastLine(
        path: String,
        times: Int,
        letter: String,
    ) {
        val state = world().portability
        state.toImport[path] =
            (state.toImport.text(path).trimEnd('\n') + "\n" + letter.repeat(times) + "\n")
                .toByteArray(Charsets.UTF_8)
    }
}
