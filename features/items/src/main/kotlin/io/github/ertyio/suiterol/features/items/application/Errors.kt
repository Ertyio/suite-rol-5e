// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.items.application

import io.github.ertyio.suiterol.features.items.domain.ItemRef
import kotlin.uuid.Uuid

sealed class ItemError(
    message: String,
) : RuntimeException(message)

/** The object does not exist in the campaign. */
class ItemNotFound(
    val id: Uuid,
) : ItemError("Item $id not found")

/** Other objects already have the same name (and disambiguator); [matches] lists them. */
class DuplicateItemName(
    val matches: List<ItemRef>,
) : ItemError("An object with the same name already exists")
