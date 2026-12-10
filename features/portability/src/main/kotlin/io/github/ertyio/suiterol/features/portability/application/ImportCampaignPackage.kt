// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.application

import io.github.ertyio.suiterol.features.portability.domain.FrontMatter
import io.github.ertyio.suiterol.features.portability.domain.PackageIssue
import io.github.ertyio.suiterol.features.portability.domain.PackageReport
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The largest package: 1 GiB (spec 013 FR-021). */
const val MAX_PACKAGE_BYTES: Long = 1L shl 30

/** Checks a package without creating anything (spec 013 FR-016): every check of an import, no database. */
class CheckCampaignPackage(
    private val porting: CampaignPorting,
    private val archives: PackageArchives,
    private val frontMatter: FrontMatter,
) {
    /** The errors and warnings of the package in [input]; throws [PackageTooLarge] over 1 GiB. */
    operator fun invoke(input: PackageInput): PackageReport =
        archives.receive(input, MAX_PACKAGE_BYTES).use { received ->
            porting.detached { PackageReader(frontMatter, it, received).read().report }
        }
}

/** The campaign an import created, with the [warnings] of the package. */
data class ImportedCampaign(
    val campaignId: Uuid,
    val name: String,
    val warnings: List<PackageIssue>,
)

/**
 * Imports a package as a new campaign, or nothing (spec 013 FR-014-FR-019). The check runs first; with no error the
 * campaign is prepared outside the list, the images are stored, every contributor writes its parts in one transaction,
 * mention links and search documents are rebuilt and only then the campaign is published. Any failure after the
 * campaign was prepared discards it.
 */
class ImportCampaignPackage(
    private val porting: CampaignPorting,
    private val archives: PackageArchives,
    private val frontMatter: FrontMatter,
    private val newCampaigns: NewCampaigns,
    private val clock: Clock = Clock.System,
) {
    /** Throws [PackageTooLarge] over 1 GiB and [PackageRejected] with every error when the package has any. */
    operator fun invoke(input: PackageInput): ImportedCampaign =
        archives.receive(input, MAX_PACKAGE_BYTES).use { received ->
            val result = porting.detached { PackageReader(frontMatter, it, received).read() }
            val plan = result.plan
            if (plan == null || !result.report.importable) throw PackageRejected(result.report.errors)
            val prepared = newCampaigns.prepare(plan.name, plan.description)
            var published = false
            try {
                porting.run(prepared.id) { write(it, plan, received) }
                val campaign = newCampaigns.publish(prepared)
                published = true
                ImportedCampaign(campaign.id, campaign.name, result.report.warnings)
            } finally {
                if (!published) newCampaigns.discard(prepared)
            }
        }

    private fun write(
        context: PortingContext,
        plan: ImportPlan,
        received: ReceivedPackage,
    ) {
        val now = clock.now()
        // One transaction for everything written: a commit per image or per text costs 10 ms or more (NFR-004).
        context.transactions.inTransaction {
            for (image in plan.images) {
                context.images.import(
                    image.id,
                    image.name,
                    image.uploadedAt ?: now,
                    received.bytes(image.path, IMAGE_LIMIT),
                )
            }
            for (contributor in context.contributors) {
                val parts = partsFor(contributor, plan.parts)
                if (parts.isNotEmpty()) contributor.import(parts, now)
            }
            for (text in plan.mentionTexts) context.mentions.sync(text.ref, text.field, text.markdown)
        }
        context.index.rebuild()
    }
}
