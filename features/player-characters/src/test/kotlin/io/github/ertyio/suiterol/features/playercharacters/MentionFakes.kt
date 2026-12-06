// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.playercharacters

import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.features.playercharacters.application.EntityRenamed
import io.github.ertyio.suiterol.features.playercharacters.application.TextMentions
import kotlin.uuid.Uuid

/** One call of [TextMentions.sync]. */
data class MentionCall(
    val entityId: Uuid,
    val field: MentionField,
    val markdown: String?,
)

/** Records the syncs and canonicalises a text by replacing "viejo" with "nuevo", as a rename would. */
class RecordingMentions : TextMentions {
    val calls = mutableListOf<MentionCall>()

    override fun sync(
        entityId: Uuid,
        field: MentionField,
        markdown: String?,
    ): String? {
        calls += MentionCall(entityId, field, markdown)
        return markdown?.replace("viejo", "nuevo")
    }
}

class RecordingRenamed : EntityRenamed {
    val ids = mutableListOf<Uuid>()

    override fun renamed(entityId: Uuid) {
        ids += entityId
    }
}
