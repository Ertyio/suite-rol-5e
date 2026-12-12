// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.links.domain.HeldItem
import io.github.ertyio.suiterol.features.links.domain.ItemAtLocation
import io.github.ertyio.suiterol.features.links.domain.ItemHolder
import io.github.ertyio.suiterol.features.links.domain.ItemLocation
import kotlinx.serialization.Serializable

/** Body of the `PUT` of a "Tiene" or an "Está en"; both fields are optional and replace what the link had. */
@Serializable
data class LinkQuantityBody(
    /** Optional: a positive decimal with a point, up to 12 digits before it and 6 after; kept as written. */
    val quantity: String? = null,
    /** Optional: free text, trimmed, 1 to 20 characters. */
    val unit: String? = null,
)

/** A PC or an NPC that has an object, with the quantity and unit of its "Tiene". */
@Serializable
data class ItemHolderDto(
    val linkId: String,
    /** The holder; its `type` is `NPC` or `PC`. */
    val holder: MemberDto,
    val quantity: String? = null,
    val unit: String? = null,
)

/** An object a PC or an NPC has, with the quantity and unit of the "Tiene". */
@Serializable
data class HeldItemDto(
    val linkId: String,
    val item: EntityRefDto,
    val quantity: String? = null,
    val unit: String? = null,
)

/** A location where an object is, with its path and the quantity and unit of the "Está en". */
@Serializable
data class ItemLocationDto(
    val linkId: String,
    val location: EntityRefDto,
    /** From the root of the location tree to the location itself, which is the last element. */
    val path: List<EntityRefDto>,
    val quantity: String? = null,
    val unit: String? = null,
)

/** An object in a location, with the quantity and unit of the "Está en". */
@Serializable
data class ItemAtLocationDto(
    val linkId: String,
    val item: EntityRefDto,
    /** The location where the object is. */
    val location: EntityRefDto,
    /** From just below the location that was asked for down to [location]; empty when it is the same one. */
    val relativePath: List<EntityRefDto>,
    val quantity: String? = null,
    val unit: String? = null,
)

internal fun ItemHolder.toDto() =
    ItemHolderDto(
        linkId.toString(),
        MemberDto(
            holder.ref.type,
            holder.ref.id.toString(),
            holder.name,
            holder.disambiguator,
            holder.inactive,
            holder.portraitImageId?.toString(),
        ),
        quantity,
        unit,
    )

internal fun HeldItem.toDto() = HeldItemDto(linkId.toString(), item.toEntityRefDto(), quantity, unit)

internal fun ItemLocation.toDto() =
    ItemLocationDto(linkId.toString(), location.toEntityRefDto(), path.map { it.toEntityRefDto() }, quantity, unit)

internal fun ItemAtLocation.toDto() =
    ItemAtLocationDto(
        linkId.toString(),
        item.toEntityRefDto(),
        location.toEntityRefDto(),
        relativePath.map { it.toEntityRefDto() },
        quantity,
        unit,
    )
