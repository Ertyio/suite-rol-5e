// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PackageSampleContext
import io.github.ertyio.suiterol.core.entitygraph.sampleId
import kotlin.time.Instant

/**
 * A fixed sample campaign, written in the terms of the format, whose export gives the examples of `FORMATO.md` (spec
 * 013 FR-012). It is the samples that each type declares in its [PackageEntry] (spec 015 FR-008): an entity of every
 * type, a link of every kind, a class that specializes another with its description (spec 014 FR-023) and a copy of
 * common knowledge.
 */
object FormatSample {
    private const val PORTRAIT = 9

    private val CREATED = Instant.parse("2026-01-10T10:00:00Z")
    private val MODIFIED = Instant.parse("2026-02-01T18:30:00Z")
    private val COPIED = Instant.parse("2026-01-20T21:15:00Z")

    /** The entity whose file is the example of the type of [entry]. */
    fun exampleOf(entry: PackageEntry): EntityRef =
        EntityRef(entry.type, sampleId(entry.samples.single { it.example }.number))

    /** The sample as an export model, over the [entries] in the order given. */
    fun model(entries: List<PackageEntry>): ExportModel {
        val refs = refsOf(entries)
        val context = Context(refs)
        return ExportModel(
            campaignName = "La Costa Rota",
            description = "Una costa de naufragios y gremios.",
            parts = entries.flatMap { entry -> entry.samples.map { it.build(context) } },
            names = refs.entries.associate { (name, ref) -> ref to name },
            images = listOf(PackageImage(sampleId(PORTRAIT), "elira", "png", CREATED)),
        )
    }

    private fun refsOf(entries: List<PackageEntry>): Map<String, EntityRef> {
        val refs = LinkedHashMap<String, EntityRef>()
        for (entry in entries) {
            for (sample in entry.samples) refs[sample.name] = EntityRef(entry.type, sampleId(sample.number))
        }
        return refs
    }

    private class Context(
        private val refs: Map<String, EntityRef>,
    ) : PackageSampleContext {
        override val created: Instant = CREATED
        override val modified: Instant = MODIFIED
        override val copied: Instant = COPIED

        override fun ref(name: String): EntityRef = checkNotNull(refs[name]) { "there is no sample named $name" }

        override fun mention(name: String): String = ref(name).let { StoredMentions.render(name, it.id) }
    }
}
