// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import io.github.ertyio.suiterol.core.campaign.application.CampaignCatalog
import io.github.ertyio.suiterol.core.campaign.domain.Campaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** [CampaignCatalog] over the `campaign` table of `index.db` ([IndexDatabase]). */
@Suppress("MagicNumber") // statement parameter and column positions
class SqliteCampaignCatalog(
    private val driver: SqlDriver,
) : CampaignCatalog {
    @Synchronized
    override fun add(campaign: Campaign) {
        driver.execute(
            null,
            "INSERT INTO campaign(id, name, name_key, description, created_at, last_used_at) VALUES (?, ?, ?, ?, ?, ?)",
            6,
        ) {
            bindString(0, campaign.id.toString())
            bindString(1, campaign.name)
            bindString(2, NameKey.of(campaign.name).value)
            bindString(3, campaign.description)
            bindLong(4, campaign.createdAt.toEpochMilliseconds())
            bindLong(5, campaign.lastUsedAt.toEpochMilliseconds())
        }
    }

    @Synchronized
    override fun list(): List<Campaign> = query("SELECT $COLUMNS FROM campaign", 0) {}

    @Synchronized
    override fun find(id: CampaignId): Campaign? =
        query("SELECT $COLUMNS FROM campaign WHERE id = ?", 1) { bindString(0, id.toString()) }.firstOrNull()

    @Synchronized
    override fun findByNameKey(key: NameKey): Campaign? =
        query("SELECT $COLUMNS FROM campaign WHERE name_key = ?", 1) { bindString(0, key.value) }.firstOrNull()

    @Synchronized
    override fun update(campaign: Campaign) {
        driver.execute(
            null,
            "UPDATE campaign SET name = ?, name_key = ?, description = ?, created_at = ?, " +
                "last_used_at = ? WHERE id = ?",
            6,
        ) {
            bindString(0, campaign.name)
            bindString(1, NameKey.of(campaign.name).value)
            bindString(2, campaign.description)
            bindLong(3, campaign.createdAt.toEpochMilliseconds())
            bindLong(4, campaign.lastUsedAt.toEpochMilliseconds())
            bindString(5, campaign.id.toString())
        }
    }

    @Synchronized
    override fun remove(id: CampaignId) {
        driver.execute(null, "DELETE FROM campaign WHERE id = ?", 1) { bindString(0, id.toString()) }
    }

    private fun query(
        sql: String,
        parameters: Int,
        binders: app.cash.sqldelight.db.SqlPreparedStatement.() -> Unit,
    ): List<Campaign> =
        driver
            .executeQuery(
                null,
                sql,
                { cursor ->
                    val out = mutableListOf<Campaign>()
                    while (cursor.next().value) out += cursor.toCampaign()
                    QueryResult.Value(out)
                },
                parameters,
                binders,
            ).value

    private fun SqlCursor.toCampaign() =
        Campaign(
            id = CampaignId(Uuid.parse(getString(0)!!)),
            name = getString(1)!!,
            description = getString(2),
            createdAt = Instant.fromEpochMilliseconds(getLong(3)!!),
            lastUsedAt = Instant.fromEpochMilliseconds(getLong(4)!!),
        )

    private companion object {
        const val COLUMNS = "id, name, description, created_at, last_used_at"
    }
}
