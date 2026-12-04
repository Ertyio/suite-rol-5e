// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.domain

import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Identity of a campaign (UUIDv7). */
@JvmInline
value class CampaignId(
    val value: Uuid,
) {
    override fun toString(): String = value.toString()

    companion object {
        /** A new id (UUIDv7). */
        fun generate(): CampaignId = CampaignId(Uuid.generateV7())
    }
}

/** A campaign: a set of entities that does not share its world with other campaigns. */
data class Campaign(
    val id: CampaignId,
    val name: String,
    val description: String?,
    val createdAt: Instant,
    /** When it was last opened; equal to [createdAt] while never opened (spec 004 FR-004). */
    val lastUsedAt: Instant,
)
