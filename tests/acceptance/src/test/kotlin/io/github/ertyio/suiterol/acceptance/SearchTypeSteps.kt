// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando

/** Steps of the type filter of `search.feature` (contracts: plan 005 §2.5, "Search (changed)"). */
class SearchTypeSteps {
    /** [types] is `;`-separated Spanish type names (PNJ, PJ, ubicación, organización), sent as repeated `type`. */
    @Cuando("busco {string} filtrando por los tipos {string}")
    fun searchFiltered(
        text: String,
        types: String,
    ) {
        val filters = splitList(types).joinToString("") { "&type=" + Labels.searchType(it.trim()) }
        world().get(world().campaignPath("search") + "?q=" + urlEncode(text) + filters)
    }
}
