// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.information

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.features.information.application.InfoItemRepository
import io.github.ertyio.suiterol.features.information.domain.InfoItem
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * [InfoItemRepository] over the `info_item` table of a campaign database (plan 006 section 3). Writes join the
 * transaction opened by the use case; instants are epoch millis and the marks are 0 or 1.
 */
class SqliteInfoItemRepository(
    database: SuiteDatabase,
) : InfoItemRepository {
    private val queries = database.infoItemQueries

    override fun insert(item: InfoItem) {
        queries.insertInfoItem(
            item.id.toString(),
            item.title,
            item.text,
            item.draft.toLong(),
            item.rumor.toLong(),
            item.createdAt.toEpochMilliseconds(),
            item.updatedAt.toEpochMilliseconds(),
        )
    }

    override fun update(item: InfoItem) {
        queries.updateInfoItem(
            item.title,
            item.text,
            item.draft.toLong(),
            item.rumor.toLong(),
            item.updatedAt.toEpochMilliseconds(),
            item.id.toString(),
        )
    }

    override fun find(id: Uuid): InfoItem? = queries.selectInfoItemById(id.toString(), ::row).executeAsOneOrNull()

    override fun delete(id: Uuid) {
        queries.deleteInfoItem(id.toString())
    }

    override fun all(
        draft: Boolean?,
        rumor: Boolean?,
    ): List<InfoItem> = queries.selectInfoItems(draft?.toLong(), rumor?.toLong(), ::row).executeAsList()

    override fun count(): Int = queries.countInfoItems().executeAsOne().toInt()
}

private fun Boolean.toLong(): Long = if (this) 1L else 0L

// Maps the columns of the generated queries.
@Suppress("LongParameterList")
private fun row(
    id: String,
    title: String?,
    text: String,
    draft: Long,
    rumor: Long,
    createdAt: Long,
    updatedAt: Long,
) = InfoItem(
    id = Uuid.parse(id),
    title = title,
    text = text,
    draft = draft != 0L,
    rumor = rumor != 0L,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)
