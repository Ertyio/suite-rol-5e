// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.links

import io.github.ertyio.suiterol.core.campaign.domain.FieldErrorCode
import io.github.ertyio.suiterol.core.campaign.domain.InvalidFields
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.domain.FreeRelation
import io.github.ertyio.suiterol.features.links.domain.RelationCategory
import io.github.ertyio.suiterol.features.links.domain.RelationLabel
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.links.domain.SUGGESTED_CATEGORIES
import io.github.ertyio.suiterol.features.links.domain.freeRelationOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlin.uuid.Uuid

class FreeRelationDomainTest {
    private val source = EntityRef(EntityType.NPC, Uuid.generateV7())
    private val target = EntityRef(EntityType.PC, Uuid.generateV7())

    private fun relation(
        inverse: String? = "hermano de",
        validity: RelationValidity = RelationValidity.UNSPECIFIED,
        highlighted: Boolean = false,
        updatedAt: Long = 0,
    ) = FreeRelation(
        Uuid.generateV7(),
        source,
        target,
        "hermana de",
        inverse,
        emptyList(),
        validity,
        draft = false,
        description = null,
        highlighted = highlighted,
        createdAt = Instant.fromEpochMilliseconds(0),
        updatedAt = Instant.fromEpochMilliseconds(updatedAt),
    )

    @Test
    fun `a label is trimmed and made one line`() {
        assertEquals("hermana de", RelationLabel.of("  hermana de  "))
        assertEquals("hermana de", RelationLabel.of("hermana\n  de"))
        assertEquals("a".repeat(80), RelationLabel.of("a".repeat(80)))
    }

    @Test
    fun `a label must have 1 to 80 characters`() {
        val empty = assertFailsWith<InvalidFields> { RelationLabel.of("   ") }
        assertEquals(listOf("label" to FieldErrorCode.REQUIRED), empty.errors.map { it.field to it.code })
        val long = assertFailsWith<InvalidFields> { RelationLabel.of("a".repeat(81)) }
        assertEquals(FieldErrorCode.TOO_LONG, long.errors.single().code)
    }

    @Test
    fun `a blank inverse label means none`() {
        assertNull(RelationLabel.inverse(null))
        assertNull(RelationLabel.inverse("   "))
        assertEquals("hermano de", RelationLabel.inverse(" hermano de "))
        assertFailsWith<InvalidFields> { RelationLabel.inverse("a".repeat(81)) }
    }

    @Test
    fun `a category must have 1 to 40 characters`() {
        assertEquals("parentesco", RelationCategory.of(" parentesco "))
        assertEquals("a".repeat(40), RelationCategory.of("a".repeat(40)))
        assertFailsWith<InvalidFields> { RelationCategory.of("") }
        assertFailsWith<InvalidFields> { RelationCategory.of("a".repeat(41)) }
    }

    @Test
    fun `the suggested categories are the twelve in order`() {
        assertEquals(12, SUGGESTED_CATEGORIES.size)
        assertEquals("parentesco", SUGGESTED_CATEGORIES.first())
        assertEquals("rivalidad", SUGGESTED_CATEGORIES.last())
    }

    @Test
    fun `the label key ignores case and accents`() {
        assertEquals(relation().copy(label = "Hermana de").labelKey, relation().copy(label = "HERMÁNA de").labelKey)
    }

    @Test
    fun `the label read from an end is the label from the source and the inverse from the target`() {
        val relation = relation()
        assertEquals("hermana de", relation.labelFrom(source.id))
        assertEquals("hermano de", relation.labelFrom(target.id))
        assertNull(relation.labelFrom(Uuid.random()))
    }

    @Test
    fun `without an inverse label the target reads the label`() {
        assertEquals("hermana de", relation(inverse = null).labelFrom(target.id))
    }

    @Test
    fun `the order puts highlighted first, then current and unspecified, future, past, newest change first`() {
        val pastNew = relation(validity = RelationValidity.PAST, updatedAt = 90)
        val futureOld = relation(validity = RelationValidity.FUTURE, updatedAt = 10)
        val currentOld = relation(validity = RelationValidity.CURRENT, updatedAt = 20)
        val unspecifiedNew = relation(validity = RelationValidity.UNSPECIFIED, updatedAt = 30)
        val starredPast = relation(validity = RelationValidity.PAST, highlighted = true, updatedAt = 1)
        val starredNew = relation(highlighted = true, updatedAt = 5)
        val ordered =
            listOf(
                pastNew,
                futureOld,
                currentOld,
                unspecifiedNew,
                starredPast,
                starredNew,
            ).sortedWith(freeRelationOrder)
        assertEquals(
            listOf(starredNew, starredPast, unspecifiedNew, currentOld, futureOld, pastNew).map { it.id },
            ordered.map { it.id },
        )
    }
}
