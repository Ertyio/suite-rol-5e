// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.links.domain.AttitudeOfNpc
import io.github.ertyio.suiterol.features.links.domain.AttitudeTowardsPc
import io.github.ertyio.suiterol.features.links.domain.LocationOfOrganization
import io.github.ertyio.suiterol.features.links.domain.OrganizationAtLocation
import io.github.ertyio.suiterol.features.links.domain.OrganizationMember
import io.github.ertyio.suiterol.features.links.domain.OrganizationOfNpc
import io.github.ertyio.suiterol.features.links.domain.OrganizationOfPc
import io.ktor.server.application.ApplicationCall
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/** A PC as it appears in the attitudes of an NPC. */
@Serializable
data class PcRefDto(
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** True for an inactive PC, which the web marks "Inactivo" (FR-005). */
    val inactive: Boolean,
    /** The image of the portrait of an NPC or a PC; absent when there is none or the entity is of another type. */
    val portraitImageId: String? = null,
)

/** Body of `PUT /npcs/{npcId}/attitudes/{pcId}`. */
@Serializable
data class SetAttitudeRequest(
    /** `TRUSTS`, `NEUTRAL`, `DISTRUSTS` or `HOSTILE`; required. */
    val value: String? = null,
    /** Optional, at most 500 characters; it needs a [value]. */
    val note: String? = null,
)

/** An attitude of an NPC towards a PC. */
@Serializable
data class AttitudeOfNpcDto(
    val linkId: String,
    val pc: PcRefDto,
    /** `TRUSTS`, `NEUTRAL`, `DISTRUSTS` or `HOSTILE`. */
    val value: String,
    val note: String? = null,
)

/** An attitude towards a PC, seen from the PC's sheet. */
@Serializable
data class AttitudeTowardsPcDto(
    val linkId: String,
    val npc: EntityRefDto,
    /** `TRUSTS`, `NEUTRAL`, `DISTRUSTS` or `HOSTILE`. */
    val value: String,
    val note: String? = null,
    /** True when the PC marked this relation as highlighted. */
    val highlighted: Boolean,
)

/** A member of an organization: an NPC or a PC. */
@Serializable
data class MemberDto(
    /** `NPC` or `PC`. */
    val type: EntityType,
    val id: String,
    val name: String,
    val disambiguator: String? = null,
    /** True for an inactive PC. */
    val inactive: Boolean,
    /** The image of the portrait of an NPC or a PC; absent when there is none or the entity is of another type. */
    val portraitImageId: String? = null,
)

/** A membership as the organization's sheet lists it. */
@Serializable
data class OrganizationMemberDto(
    val linkId: String,
    val member: MemberDto,
)

/** A membership as an NPC's sheet lists it. */
@Serializable
data class OrganizationOfNpcDto(
    val linkId: String,
    val organization: EntityRefDto,
)

/** A membership as a PC's sheet lists it, with what its collapsible shows. The secret part is never included. */
@Serializable
data class OrganizationOfPcDto(
    val linkId: String,
    val organization: EntityRefDto,
    val types: List<String>,
    val description: String? = null,
    /** True when the PC marked this relation as highlighted. */
    val highlighted: Boolean,
)

/** A location where an organization operates, with the path that leads to it. */
@Serializable
data class LocationOfOrganizationDto(
    val linkId: String,
    val location: EntityRefDto,
    /** From the root of the location tree to the location itself, which is the last element. */
    val path: List<EntityRefDto>,
)

/** An organization operating at a location. */
@Serializable
data class OrganizationAtLocationDto(
    val linkId: String,
    val organization: EntityRefDto,
    /** The location where the organization operates. */
    val location: EntityRefDto,
    /** From just below the location that was asked for down to [location]; empty when it is the same one. */
    val relativePath: List<EntityRefDto>,
)

internal fun EntitySummary.toPcRefDto() =
    PcRefDto(ref.id.toString(), name, disambiguator, inactive, portraitImageId?.toString())

internal fun AttitudeOfNpc.toDto() = AttitudeOfNpcDto(linkId.toString(), pc.toPcRefDto(), value.name, note)

internal fun AttitudeTowardsPc.toDto(): AttitudeTowardsPcDto {
    val npcRef = npc.toEntityRefDto()
    return AttitudeTowardsPcDto(linkId.toString(), npcRef, value.name, note, highlighted)
}

internal fun OrganizationMember.toDto() =
    OrganizationMemberDto(
        linkId.toString(),
        MemberDto(
            member.ref.type,
            member.ref.id.toString(),
            member.name,
            member.disambiguator,
            member.inactive,
            member.portraitImageId?.toString(),
        ),
    )

internal fun OrganizationOfNpc.toDto() = OrganizationOfNpcDto(linkId.toString(), organization.toEntityRefDto())

internal fun OrganizationOfPc.toDto() =
    OrganizationOfPcDto(linkId.toString(), organization.toEntityRefDto(), types, description, highlighted)

internal fun LocationOfOrganization.toDto() =
    LocationOfOrganizationDto(linkId.toString(), location.toEntityRefDto(), path.map { it.toEntityRefDto() })

internal fun OrganizationAtLocation.toDto() =
    OrganizationAtLocationDto(
        linkId.toString(),
        organization.toEntityRefDto(),
        location.toEntityRefDto(),
        relativePath.map { it.toEntityRefDto() },
    )

/** A path parameter (`{memberId}`, `{linkId}`…) as an id; a malformed one throws [MalformedPathId] (404). */
internal fun ApplicationCall.pathIdOrNotFound(name: String): Uuid =
    parameters[name]?.let { runCatching { Uuid.parse(it) }.getOrNull() } ?: throw MalformedPathId(name)
