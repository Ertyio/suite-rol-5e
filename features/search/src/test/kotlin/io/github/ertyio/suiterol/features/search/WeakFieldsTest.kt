// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.search.domain.RELATIONS_FIELD
import io.github.ertyio.suiterol.features.search.domain.displayedField
import io.github.ertyio.suiterol.features.search.domain.isWeakField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeakFieldsTest {
    @Test
    fun `the text of an information item and a common knowledge block are weak`() {
        assertTrue(isWeakField(EntityType.INFORMATION, "text"))
        assertTrue(isWeakField(EntityType.ORGANIZATION, "commonKnowledge"))
        assertTrue(isWeakField(EntityType.CHARACTER_CLASS, "commonKnowledge"))
    }

    @Test
    fun `names, descriptions, secrets and the bold spans are not weak`() {
        assertFalse(isWeakField(EntityType.INFORMATION, "name"))
        assertFalse(isWeakField(EntityType.INFORMATION, "emphasis"))
        assertFalse(isWeakField(EntityType.LOCATION, "description"))
        assertFalse(isWeakField(EntityType.LOCATION, "commonKnowledgeEmphasis"))
        assertFalse(isWeakField(EntityType.NPC, "text"))
    }

    @Test
    fun `the bold spans are shown as the text they repeat`() {
        assertEquals("text", displayedField("emphasis"))
        assertEquals("commonKnowledge", displayedField("commonKnowledgeEmphasis"))
        assertEquals("description", displayedField("description"))
    }

    @Test
    fun `the labels of free relations are not weak and are shown as relations`() {
        EntityType.entries.forEach { assertFalse(isWeakField(it, "relations")) }
        assertEquals(RELATIONS_FIELD, displayedField(RELATIONS_FIELD))
    }
}
