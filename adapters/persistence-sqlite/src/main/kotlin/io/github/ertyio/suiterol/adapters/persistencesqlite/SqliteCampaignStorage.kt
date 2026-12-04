// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import io.github.ertyio.suiterol.core.campaign.application.CampaignStorage
import io.github.ertyio.suiterol.core.campaign.application.StorageOpenResult
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId

/** [CampaignStorage] over [CampaignDatabases]: `campaigns/<campaignId>/campaign.db`. */
class SqliteCampaignStorage(
    private val databases: CampaignDatabases,
) : CampaignStorage {
    override fun create(id: CampaignId) = databases.create(id)

    override fun open(id: CampaignId): StorageOpenResult =
        try {
            databases.open(id)
            StorageOpenResult.Opened
        } catch (_: NewerSchemaVersion) {
            StorageOpenResult.NewerVersion
        }

    override fun delete(id: CampaignId) = databases.delete(id)
}
