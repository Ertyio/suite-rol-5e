// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.application

import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.core.entitygraph.text
import io.github.ertyio.suiterol.features.portability.domain.ExportModel
import io.github.ertyio.suiterol.features.portability.domain.FileNames
import io.github.ertyio.suiterol.features.portability.domain.FormatDeclarations
import io.github.ertyio.suiterol.features.portability.domain.FormatDocuments
import io.github.ertyio.suiterol.features.portability.domain.FrontMatter
import io.github.ertyio.suiterol.features.portability.domain.PackageLayout
import io.github.ertyio.suiterol.features.portability.domain.PackageRenderer
import io.github.ertyio.suiterol.features.portability.domain.mergeParts
import kotlin.uuid.Uuid

/** The `.zip` of a campaign, built in a temporary file: the [fileName] to offer it as, its [size], and its bytes. */
class ExportedPackage(
    val fileName: String,
    private val built: BuiltPackage,
) : AutoCloseable {
    /** The size of the archive in bytes. */
    val size: Long get() = built.size

    /** Writes the archive to [output]. */
    fun writeTo(output: PackageOutput) = built.writeTo(output)

    /** Deletes the temporary file. */
    override fun close() = built.close()
}

/**
 * Exports a whole campaign as a package (spec 013 FR-001-FR-012): every contributor exports its parts, the files are
 * rendered in a fixed order and written to a temporary zip while the campaign is held (NFR-004).
 */
class ExportCampaignPackage(
    private val porting: CampaignPorting,
    private val archives: PackageArchives,
    private val frontMatter: FrontMatter,
) {
    /** The package of the campaign [campaignId]; the caller closes it. */
    operator fun invoke(campaignId: Uuid): ExportedPackage = porting.run(campaignId) { build(it) }

    private fun build(context: PortingContext): ExportedPackage {
        val campaign = checkNotNull(context.campaign) { "export needs a campaign" }
        val declarations = FormatDeclarations(context.contributors, context.packageEntries)
        val parts = mergeParts(context.contributors.flatMap { it.export() })
        val names = parts.associate { it.ref to (declarations.nameOf(it) ?: fallbackName(it)) }
        val model = ExportModel(campaign.name, campaign.description, parts, names, context.images.all())
        val files = PackageRenderer(declarations, frontMatter).render(model)
        val documents = FormatDocuments(declarations, frontMatter)
        archives.newPackage().use { builder ->
            builder.text(PackageLayout.CAMPAIGN_FILE, checkNotNull(files.first().text))
            builder.text(PackageLayout.FORMAT_FILE, documents.description())
            builder.text(PackageLayout.SCHEMA_FILE, documents.schema())
            for (file in files.drop(1)) {
                val imageId = file.imageId
                if (imageId == null) {
                    builder.text(file.path, checkNotNull(file.text))
                } else {
                    builder.bytes(file.path, context.images.bytes(imageId))
                }
            }
            return ExportedPackage(FileNames.clean(campaign.name) + ".zip", builder.finish())
        }
    }

    private fun fallbackName(part: PortablePart): String =
        part.header.text("nombre") ?: part.header.text("titulo") ?: FileNames.UNNAMED
}
