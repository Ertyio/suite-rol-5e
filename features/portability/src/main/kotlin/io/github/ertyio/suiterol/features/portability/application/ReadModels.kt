// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortablePart
import io.github.ertyio.suiterol.features.portability.domain.PackageReport
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** An image to import: kept [id] and [name], its [path] in the package and its time (null: the import time). */
data class PlannedImage(
    val id: Uuid,
    val name: String,
    val path: String,
    val uploadedAt: Instant?,
)

/** A text whose mention links are rebuilt after the import. */
data class MentionText(
    val ref: EntityRef,
    val field: MentionField,
    val markdown: String,
)

/** What an import writes, as read from a package with no errors. */
data class ImportPlan(
    val name: String,
    val description: String?,
    val images: List<PlannedImage>,
    val parts: List<PortablePart>,
    val mentionTexts: List<MentionText>,
)

/** What reading a package found: the [report] and, when it has no errors, the [plan]. */
data class ReadResult(
    val report: PackageReport,
    val plan: ImportPlan?,
)
