// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

/** Writes synthetic campaigns from a seed (T03). It knows no data folder: it only builds text. */
@Suppress("UnusedParameter") // the body is written in T03
object CampaignGenerator {
    /** The files of the package: path -> text, sorted by path. */
    fun generate(parameters: GeneratorParameters): Map<String, String> = TODO("T03")
}
