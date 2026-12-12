// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.search

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.search.domain.displayedField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeakFieldsTest {
    @Test
    fun `the text of an information item and a common knowledge block are weak`() {
        assertTrue(testRules.isWeakField(EntityType.INFORMATION, "text"))
        assertTrue(testRules.isWeakField(EntityType.ORGANIZATION, "commonKnowledge"))
        assertTrue(testRules.isWeakField(EntityType.CHARACTER_CLASS, "commonKnowledge"))
    }

    @Test
    fun `names, descriptions, secrets and the bold spans are not weak`() {
        assertFalse(testRules.isWeakField(EntityType.INFORMATION, "name"))
        assertFalse(testRules.isWeakField(EntityType.INFORMATION, "emphasis"))
        assertFalse(testRules.isWeakField(EntityType.LOCATION, "description"))
        assertFalse(testRules.isWeakField(EntityType.LOCATION, "commonKnowledgeEmphasis"))
        assertFalse(testRules.isWeakField(EntityType.NPC, "text"))
    }

    @Test
    fun `the bold spans are shown as the text they repeat`() {
        assertEquals("text", displayedField("emphasis"))
        assertEquals("commonKnowledge", displayedField("commonKnowledgeEmphasis"))
        assertEquals("description", displayedField("description"))
    }

    @Test
    fun `a stale relations field of an old document is an ordinary field, not weak and shown as itself`() {
        EntityType.entries.forEach { assertFalse(testRules.isWeakField(it, "relations")) }
        assertEquals("relations", displayedField("relations"))
    }
}
