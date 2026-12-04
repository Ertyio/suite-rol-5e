// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.entitygraph

/** Who may see a piece of data. [GameMasterOnly] is the default. */
sealed interface Visibility {
    /** Only the game master. */
    data object GameMasterOnly : Visibility

    /** The whole party. */
    data object Party : Visibility

    /** Only the given characters. */
    data class Characters(
        val refs: Set<EntityRef>,
    ) : Visibility

    companion object {
        /** The visibility of anything not explicitly shared. */
        val DEFAULT: Visibility = GameMasterOnly
    }
}
