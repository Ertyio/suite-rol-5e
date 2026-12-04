// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.links

import io.github.ertyio.suiterol.adapters.persistencesqlite.SuiteDatabase
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.LinkKind
import io.github.ertyio.suiterol.core.entitygraph.Visibility
import io.github.ertyio.suiterol.features.links.application.LinkRepository
import io.github.ertyio.suiterol.features.links.domain.Link
import kotlin.time.Instant
import kotlin.uuid.Uuid

private const val GAME_MASTER_ONLY = "GAME_MASTER_ONLY"
private const val PARTY = "PARTY"

/**
 * [LinkRepository] over the `link` table of a campaign database (plan 004 section 3). Writes join the transaction
 * opened by the use case; instants are epoch millis. Only the visibilities of spec 004 are stored: game master
 * only and the whole party; per-character visibility waits for the spec that needs it.
 */
class SqliteLinkRepository(
    database: SuiteDatabase,
) : LinkRepository {
    private val queries = database.linkQueries

    override fun insertIfAbsent(link: Link): Boolean {
        if (exists(link.kind, link.source.id, link.target.id)) return false
        queries.insertLink(
            link.id.toString(),
            link.kind.name,
            link.source.type.name,
            link.source.id.toString(),
            link.target.type.name,
            link.target.id.toString(),
            visibilityName(link.visibility),
            null,
            link.createdAt.toEpochMilliseconds(),
        )
        return true
    }

    override fun delete(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean {
        val existed = exists(kind, sourceId, targetId)
        queries.deleteLink(kind.name, sourceId.toString(), targetId.toString())
        return existed
    }

    override fun fromSource(
        kind: LinkKind,
        sourceId: Uuid,
    ): List<Link> = queries.selectFromSource(kind.name, sourceId.toString(), ::row).executeAsList()

    override fun toTargets(
        kind: LinkKind,
        targetIds: Collection<Uuid>,
    ): List<Link> {
        if (targetIds.isEmpty()) return emptyList()
        return queries.selectToTargets(kind.name, targetIds.map { it.toString() }, ::row).executeAsList()
    }

    private fun exists(
        kind: LinkKind,
        sourceId: Uuid,
        targetId: Uuid,
    ): Boolean = queries.existsLink(kind.name, sourceId.toString(), targetId.toString()).executeAsOne() > 0
}

private fun visibilityName(visibility: Visibility): String =
    when (visibility) {
        Visibility.GameMasterOnly -> GAME_MASTER_ONLY
        Visibility.Party -> PARTY
        is Visibility.Characters -> throw UnsupportedOperationException("Per-character visibility is not stored yet")
    }

private fun visibilityOf(name: String): Visibility =
    when (name) {
        GAME_MASTER_ONLY -> Visibility.GameMasterOnly
        PARTY -> Visibility.Party
        else -> error("Unsupported link visibility $name")
    }

// Maps the columns of the generated queries.
@Suppress("LongParameterList", "UnusedParameter")
private fun row(
    id: String,
    kind: String,
    sourceType: String,
    sourceId: String,
    targetType: String,
    targetId: String,
    visibility: String,
    visibilityCharacters: String?,
    createdAt: Long,
) = Link(
    id = Uuid.parse(id),
    kind = LinkKind.valueOf(kind),
    source = EntityRef(EntityType.valueOf(sourceType), Uuid.parse(sourceId)),
    target = EntityRef(EntityType.valueOf(targetType), Uuid.parse(targetId)),
    visibility = visibilityOf(visibility),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
)
