// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations

import io.github.ertyio.suiterol.features.organizations.application.OrganizationCommonKnowledge
import io.github.ertyio.suiterol.features.organizations.application.OrganizationKnowledge
import kotlin.uuid.Uuid

/** The block text and emphasis of each source, the copies kept and the calls of `sourceRemoved`, in memory. */
class FakeKnowledge :
    OrganizationCommonKnowledge,
    OrganizationKnowledge {
    val texts = mutableMapOf<Uuid, String>()
    val emphases = mutableMapOf<Uuid, String>()
    val copies = mutableMapOf<Uuid, Int>()
    val removed = mutableListOf<Pair<Uuid, String>>()

    override fun text(id: Uuid): String? = texts[id]

    override fun emphasis(id: Uuid): String? = emphases[id]

    override fun copiesKept(id: Uuid): Int = copies[id] ?: 0

    override fun sourceRemoved(
        id: Uuid,
        lastName: String,
    ) {
        removed += id to lastName
    }
}
