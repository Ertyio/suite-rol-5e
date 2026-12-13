// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

/** The eight entity folders of a package in format v2 and the `tipo` their headers carry (`format/v2/FORMATO.md`). */
enum class PackageFolder(
    val folder: String,
    val type: String,
) {
    PJS("pjs", "pj"),
    PNJS("pnjs", "pnj"),
    UBICACIONES("ubicaciones", "ubicacion"),
    ORGANIZACIONES("organizaciones", "organizacion"),
    INFORMACION("informacion", "informacion"),
    CLASES("clases", "clase"),
    CONCEPTOS("conceptos", "concepto"),
    OBJETOS("objetos", "objeto"),
}
