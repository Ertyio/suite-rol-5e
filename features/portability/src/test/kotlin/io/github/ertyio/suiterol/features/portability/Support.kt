// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.features.portability.application.ExportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.PackageOutput
import io.github.ertyio.suiterol.features.portability.application.partsFor
import io.github.ertyio.suiterol.features.portability.domain.FormatSample
import java.io.ByteArrayOutputStream
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Loads the sample of [SampleFixture] into the fake contributors and the fake images of the harness. */
fun Harness.loadSample() {
    val model = FormatSample.model(SampleFixture.entries())
    for (contributor in contributors) contributor.stored += partsFor(contributor, model.parts)
    for (image in model.images) {
        images.import(
            image.id,
            image.name,
            Instant.parse("2026-01-10T10:00:00Z"),
            FakeImages.png(1),
        )
    }
}

/** The bytes of the package the export of the harness's campaign produces. */
fun Harness.exportBytes(): ByteArray {
    val exported = ExportCampaignPackage(porting, archives, frontMatter)(Uuid.generateV7())
    val out = ByteArrayOutputStream()
    exported.use { it.writeTo(PackageOutput { b, o, l -> out.write(b, o, l) }) }
    return out.toByteArray()
}

/** The files of an export as path to text (images as their size). */
fun Harness.exportTexts(): Map<String, String> =
    unzip(exportBytes()).mapValues { (path, bytes) ->
        if (path.startsWith("imagenes/")) "<${bytes.size} bytes>" else bytes.decodeToString()
    }
