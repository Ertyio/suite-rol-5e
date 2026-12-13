// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.nio.file.Path

/** Packs an unpacked campaign folder into the `.zip` the application imports (T03). */
@Suppress("UnusedParameter") // the body is written in T03
object CampaignPacker {
    /** Every `.md` below [folder], sorted by path, with fixed entry times, so the same folder gives the same bytes. */
    fun pack(folder: Path): ByteArray = TODO("T03")
}
