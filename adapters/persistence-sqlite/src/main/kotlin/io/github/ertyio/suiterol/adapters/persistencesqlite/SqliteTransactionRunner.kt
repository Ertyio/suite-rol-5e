// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite

import app.cash.sqldelight.Transacter
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner

/**
 * [TransactionRunner] over one open campaign database. A nested call joins the outer transaction;
 * an exception anywhere rolls the whole transaction back. Built per request, inside
 * [CampaignDatabases.withCampaign], from [CampaignConnection.database].
 */
class SqliteTransactionRunner(
    private val transacter: Transacter,
) : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = transacter.transactionWithResult { block() }
}
