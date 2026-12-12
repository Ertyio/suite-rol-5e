// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.entitygraph.EntitySummary
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.information.application.InfoItemChanges
import io.github.ertyio.suiterol.features.information.application.InfoItemNotFound
import io.github.ertyio.suiterol.features.information.application.InfoItemView
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlin.uuid.Uuid

/** An entity an information item is about. */
@Serializable
data class AboutEntityDto(
    val id: String,
    /** The name of an `EntityType` other than `INFORMATION`: an information item is not about another one. */
    val type: EntityType,
    val name: String,
    val disambiguator: String? = null,
    /** The image of the portrait of an NPC or a PC; absent when there is none or the entity is of another type. */
    val portraitImageId: String? = null,
)

/** An information item with its whole text. */
@Serializable
data class InfoItemDto(
    val id: String,
    /** Absent when the item has no title. */
    val title: String? = null,
    /** Markdown, stored as written. */
    val text: String,
    /** The title or, without one, the start of the text without Markdown syntax (60 characters at most). */
    val displayName: String,
    /** True when the item is a draft, not yet canon. */
    val draft: Boolean,
    /** True when the item is a rumour or belief that may be false. */
    val rumor: Boolean,
    /** When the item last changed (title, text, mark or link). */
    val updatedAt: String,
    /** The entities the item is about, in the order they were linked. */
    val about: List<AboutEntityDto>,
)

/** An information item as the view lists it, without its text. */
@Serializable
data class InfoItemRowDto(
    val id: String,
    val displayName: String,
    val draft: Boolean,
    val rumor: Boolean,
    val updatedAt: String,
    val about: List<AboutEntityDto>,
)

/** Body of `POST /api/campaigns/{campaignId}/information`. */
@Serializable
data class CreateInfoItemRequest(
    /** Required, 1 to 20,000 characters of Markdown after trimming. */
    val text: String = "",
    /** Optional, at most 120 characters. */
    val title: String? = null,
    /** Optional id of a PC, NPC, location, organization, class or world concept the item is created about. */
    val aboutEntityId: String? = null,
)

private fun EntitySummary.toAboutDto() =
    AboutEntityDto(ref.id.toString(), ref.type, name, disambiguator, portraitImageId?.toString())

internal fun InfoItemView.toDto() =
    InfoItemDto(
        item.id.toString(),
        item.title,
        item.text,
        displayName,
        item.draft,
        item.rumor,
        item.updatedAt.toString(),
        about.map { it.toAboutDto() },
    )

internal fun InfoItemView.toRowDto() =
    InfoItemRowDto(
        item.id.toString(),
        displayName,
        item.draft,
        item.rumor,
        item.updatedAt.toString(),
        about.map { it.toAboutDto() },
    )

/** The id of the entity a new item is about; a malformed one is an unknown entity (404 `not-found`). */
internal fun String.toAboutEntityId(): Uuid =
    runCatching { Uuid.parse(this) }.getOrNull() ?: throw MalformedPathId("aboutEntityId")

private fun JsonObject.optionalText(key: String): String? =
    when (val value = this[key]) {
        null, JsonNull -> null
        is JsonPrimitive -> if (value.isString) value.content else throw MalformedBody()
        else -> throw MalformedBody()
    }

private fun JsonObject.flag(key: String): Change<Boolean> =
    if (key in this) {
        Change.Set((this[key] as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull ?: throw MalformedBody())
    } else {
        Change.Keep
    }

/** Reads the PATCH body of an item: an absent member is unchanged, `title: null` clears the title. */
internal fun JsonObject.toInfoItemChanges(): InfoItemChanges =
    InfoItemChanges(
        title = if ("title" in this) Change.Set(optionalText("title")) else Change.Keep,
        text = if ("text" in this) Change.Set(optionalText("text").orEmpty()) else Change.Keep,
        draft = flag("draft"),
        rumor = flag("rumor"),
    )

/** Maps the errors of the information items to problems; called by [installProblemDetails]. */
internal fun StatusPagesConfig.informationProblems() {
    exception<InfoItemNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
}
