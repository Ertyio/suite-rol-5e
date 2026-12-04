// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/** Port that runs writes spanning several features atomically. */
interface TransactionRunner {
    /** Runs [block] in a transaction; a nested call joins the outer transaction. */
    fun <T> inTransaction(block: () -> T): T
}
