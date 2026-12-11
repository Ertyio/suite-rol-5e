// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.adapters.persistencesqlite.search

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.SearchTraits
import io.github.ertyio.suiterol.features.search.domain.TraitSearchRules

/** The traits the owners declare today: only the information items have any. */
val testSearchRules =
    TraitSearchRules { type ->
        if (type ==
            EntityType.INFORMATION
        ) {
            SearchTraits(weakFields = setOf("text"), namedBySummary = true)
        } else {
            SearchTraits()
        }
    }
