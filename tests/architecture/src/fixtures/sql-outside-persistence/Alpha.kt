// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.alpha.infrastructure

import app.cash.sqldelight.db.SqlDriver
import java.sql.Connection

class Alpha(val driver: SqlDriver, val connection: Connection)
