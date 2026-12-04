// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.application

import io.github.ertyio.suiterol.core.campaign.domain.Campaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.entitygraph.EntityType

/** The index of campaigns (`index.db`). */
interface CampaignCatalog {
    fun add(campaign: Campaign)

    /** Every campaign, in no particular order. */
    fun list(): List<Campaign>

    fun find(id: CampaignId): Campaign?

    fun findByNameKey(key: NameKey): Campaign?

    /** Replaces the row with the same id. */
    fun update(campaign: Campaign)

    fun remove(id: CampaignId)
}

/** Result of opening the database of a campaign. */
sealed interface StorageOpenResult {
    /** Opened (previous one closed) and migrated to the current schema. */
    data object Opened : StorageOpenResult

    /** Its schema is newer than the app's; nothing was opened or modified. */
    data object NewerVersion : StorageOpenResult
}

/** The folder and database of each campaign. */
interface CampaignStorage {
    /** Creates the folder and a database at the current schema version. */
    fun create(id: CampaignId)

    fun open(id: CampaignId): StorageOpenResult

    /** Deletes the folder of the campaign with its database. */
    fun delete(id: CampaignId)
}

/** What a campaign contains. */
interface CampaignContents {
    /** Number of entities of each type in the campaign (types without entities may be absent). */
    fun counts(id: CampaignId): Map<EntityType, Int>
}
