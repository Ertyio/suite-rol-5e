// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.application

import io.github.ertyio.suiterol.core.campaign.domain.Campaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class FakeClock(
    var current: Instant = Instant.parse("2026-01-01T10:00:00Z"),
) : Clock {
    override fun now(): Instant = current

    fun advance() {
        current += 1.minutes
    }
}

class FakeCatalog : CampaignCatalog {
    val rows = linkedMapOf<CampaignId, Campaign>()

    override fun add(campaign: Campaign) {
        rows[campaign.id] = campaign
    }

    override fun list(): List<Campaign> = rows.values.toList()

    override fun find(id: CampaignId): Campaign? = rows[id]

    override fun findByNameKey(key: NameKey): Campaign? = rows.values.firstOrNull { NameKey.of(it.name) == key }

    override fun update(campaign: Campaign) {
        rows[campaign.id] = campaign
    }

    override fun remove(id: CampaignId) {
        rows.remove(id)
    }
}

class FakeStorage : CampaignStorage {
    val folders = mutableSetOf<CampaignId>()
    val newer = mutableSetOf<CampaignId>()
    var opened: CampaignId? = null

    override fun create(id: CampaignId) {
        folders += id
    }

    override fun open(id: CampaignId): StorageOpenResult {
        if (id in newer) return StorageOpenResult.NewerVersion
        opened = id
        return StorageOpenResult.Opened
    }

    override fun delete(id: CampaignId) {
        folders -= id
    }
}

class FakeContents(
    private val counts: Map<EntityType, Int> = emptyMap(),
) : CampaignContents {
    override fun counts(id: CampaignId): Map<EntityType, Int> = counts
}
