// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals

/** Entity kinds as the scenarios name them. `path` is the resource under `/api/campaigns/{id}/`. */
enum class Kind(
    val key: String,
    val path: String,
) {
    NPC("npc", "npcs"),
    LOCATION("location", "locations"),
    PC("pc", "player-characters"),
    ORGANIZATION("organization", "organizations"),
    CHARACTER_CLASS("class", "character-classes"),
    WORLD_CONCEPT("concept", "concepts"),
    ITEM("item", "items"),
    ;

    companion object {
        fun ofSpanish(word: String): Kind =
            when (word) {
                "PNJ" -> {
                    NPC
                }

                "ubicación" -> {
                    LOCATION
                }

                "PJ" -> {
                    PC
                }

                "organización" -> {
                    ORGANIZATION
                }

                "clase u oficio" -> {
                    CHARACTER_CLASS
                }

                "concepto" -> {
                    WORLD_CONCEPT
                }

                "objeto" -> {
                    ITEM
                }

                else -> {
                    error(
                        "unknown entity type '$word' " +
                            "(expected PNJ, PJ, ubicación, organización, clase u oficio, concepto, objeto)",
                    )
                }
            }
    }
}

/** Creates a campaign and, on 201, remembers it as the current one. Does not assert. */
fun createCampaign(
    name: String,
    description: String? = null,
) {
    val w = world()
    w.post("/api/campaigns", jsonObject("name" to name, "description" to description))
    rememberCampaign(w)
}

/** Remembers the campaign in the last response (a 201 or 200 with `id` and `name`) and makes it current. */
fun rememberCampaign(w: ServerWorld = world()) {
    if (w.status == 201) {
        val created = w.json.jsonObject
        val name = created.getValue("name").jsonPrimitive.content
        w.campaignIds[name] = created.getValue("id").jsonPrimitive.content
        w.currentCampaign = name
    }
    // Two campaigns written in the same millisecond would have the same last use.
    Thread.sleep(CLOCK_TICK_MS)
}

/** POSTs an entity into the current campaign and, on 201, remembers it. Does not assert. */
fun createEntity(
    kind: Kind,
    payload: JsonObject,
    path: String = world().campaignPath(kind.path),
) {
    val w = world()
    w.post(path, payload)
    if (w.status == 201) w.remember(kind.key, w.json.jsonObject)
}

/** As [createEntity], failing the scenario when the server does not answer 201 (used by "Dado" steps). */
fun givenEntity(
    kind: Kind,
    payload: JsonObject,
) {
    createEntity(kind, payload)
    assertEquals(201, world().status, "setup of ${kind.key} $payload failed: ${world().body}")
}

/** PATCHes an entity of the current campaign; on 200 the entity is remembered under its new display name. */
fun patchEntity(
    kind: Kind,
    key: String,
    payload: JsonObject,
) {
    val w = world()
    val id = w.entityId(kind.key, key)
    w.patch(w.campaignPath(kind.path, id), payload)
    if (w.status == 200) {
        w.forget(kind.key, key)
        w.remember(kind.key, w.json.jsonObject)
    }
}

/** Builds a JSON object from pairs; `null` values become JSON null, absent keys are not sent (use [omitNulls]). */
fun jsonObject(vararg pairs: Pair<String, Any?>): JsonObject =
    buildJsonObject {
        for ((k, v) in pairs) if (v != null) put(k, toJson(v))
    }

fun toJson(value: Any?): JsonElement =
    when (value) {
        null -> JsonNull
        is JsonElement -> value
        is String -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is Boolean -> JsonPrimitive(value)
        is List<*> -> JsonArray(value.map { toJson(it) })
        else -> error("cannot convert $value to JSON")
    }

/** A `;`-separated list as scenarios write it; the pieces are NOT trimmed (the server must do it). */
fun splitList(text: String): List<String> = if (text.isBlank()) emptyList() else text.split(";")

/** Display name key: `Elira` or `Elira (del puerto)`. */
fun key(
    name: String,
    disambiguator: String?,
): String = if (disambiguator == null) name else "$name ($disambiguator)"

private const val CLOCK_TICK_MS = 5L
