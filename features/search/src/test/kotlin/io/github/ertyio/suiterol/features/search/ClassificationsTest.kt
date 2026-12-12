// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.ClassLabel
import io.github.ertyio.suiterol.core.entitygraph.Classification
import io.github.ertyio.suiterol.core.entitygraph.ClassificationKind
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.search.application.ClassificationValues
import io.github.ertyio.suiterol.features.search.application.ClassifiedIds
import io.github.ertyio.suiterol.features.search.application.FilterValue
import io.github.ertyio.suiterol.features.search.application.FilterValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Spec 017 FR-019, FR-021, FR-024, FR-025: the values of a filter and the entities that have them. */
class ClassificationsTest {
    private val day1 = Instant.parse("2026-12-01T10:00:00Z")
    private val day2 = Instant.parse("2026-12-02T10:00:00Z")
    private val day3 = Instant.parse("2026-12-03T10:00:00Z")
    private val first = Uuid.generateV7()
    private val second = Uuid.generateV7()
    private val third = Uuid.generateV7()

    private fun classificationOf(vararg labels: ClassLabel) =
        { type: EntityType ->
            if (type == EntityType.ORGANIZATION) {
                object : Classification {
                    override val kind = ClassificationKind.TYPE

                    override fun labels(): List<ClassLabel> = labels.toList()
                }
            } else {
                null
            }
        }

    @Test
    fun `values are folded, counted by distinct entity, in the oldest spelling and in alphabetical order`() {
        val values =
            FilterValues(
                classificationOf(
                    ClassLabel(second, "religión", day2),
                    ClassLabel(first, "Religión", day1),
                    ClassLabel(first, "religion", day1),
                    ClassLabel(third, "gremio", day3),
                    ClassLabel(second, "Culto", day2),
                    ClassLabel(third, "  ", day3),
                ),
            )(EntityType.ORGANIZATION)
        assertEquals(
            ClassificationValues(
                ClassificationKind.TYPE,
                listOf(FilterValue("Culto", 1), FilterValue("gremio", 1), FilterValue("Religión", 2)),
            ),
            values,
        )
    }

    @Test
    fun `a type without classification has no values and no ids`() {
        assertNull(FilterValues(classificationOf())(EntityType.NPC))
        assertNull(ClassifiedIds(classificationOf())(EntityType.NPC, setOf("x")))
    }

    @Test
    fun `an entity has a value when any of its labels equals it ignoring case and accents, and nothing else`() {
        val ids =
            ClassifiedIds(
                classificationOf(
                    ClassLabel(first, "Herrero", day1),
                    ClassLabel(second, "Forjador de ecos", day2),
                    ClassLabel(third, "gremio", day3),
                    ClassLabel(third, "HERRERO", day3),
                ),
            )
        assertEquals(setOf(first, third), ids(EntityType.ORGANIZATION, setOf("herrero")))
        assertEquals(setOf(first, second, third), ids(EntityType.ORGANIZATION, setOf("HÉRRERO", "forjador de ecos")))
        assertEquals(emptySet(), ids(EntityType.ORGANIZATION, emptySet()))
    }
}
