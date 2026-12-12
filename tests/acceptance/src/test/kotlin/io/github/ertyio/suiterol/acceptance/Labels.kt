// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.util.UUID

/** Spanish labels of the scenarios -> API values (spec 005 §8, "New": API values). */
object Labels {
    const val UNSET = "Sin indicar"

    private val partyStances =
        mapOf(
            "Desconocido" to "UNKNOWN",
            "Aliado" to "ALLY",
            "Acompañante" to "COMPANION",
            "Ex-acompañante" to "FORMER_COMPANION",
            "Enemigo" to "ENEMY",
        )
    private val narrativeStatuses =
        mapOf("Vivo" to "ALIVE", "Herido" to "WOUNDED", "Desaparecido" to "MISSING", "Muerto" to "DEAD")
    private val attitudes =
        mapOf("Confía" to "TRUSTS", "Neutral" to "NEUTRAL", "Desconfía" to "DISTRUSTS", "Hostil" to "HOSTILE")
    private val searchTypes =
        mapOf(
            "PNJ" to "NPC",
            "PJ" to "PC",
            "ubicación" to "LOCATION",
            "organización" to "ORGANIZATION",
            "clase u oficio" to "CHARACTER_CLASS",
            "concepto" to "WORLD_CONCEPT",
            "objeto" to "ITEM",
            "información" to "INFORMATION",
            "relación" to "RELATION",
        )

    fun partyStance(label: String): String = lookup(partyStances, label, "party stance")

    fun narrativeStatus(label: String): String = lookup(narrativeStatuses, label, "narrative status")

    fun attitude(label: String): String = lookup(attitudes, label, "attitude")

    fun searchType(label: String): String = lookup(searchTypes, label, "entity type")

    /** A filter value: "Todos" is no filter (null), "Sin indicar" is `NONE`. */
    fun filter(
        label: String,
        translate: (String) -> String,
    ): String? =
        when (label) {
            "Todos" -> null
            UNSET -> "NONE"
            else -> translate(label)
        }

    private fun lookup(
        map: Map<String, String>,
        label: String,
        what: String,
    ): String = map[label] ?: error("unknown $what '$label' (expected one of ${map.keys})")
}

/** Separator of the human-readable paths used by the scenarios. */
const val PATH_SEPARATOR = " › "

/** The last response as a list of objects. */
fun responseEntries(): List<JsonObject> = (world().json as JsonArray).map { it.jsonObject }

/** `Gremio › Puerto` from a JSON array of entity refs. */
fun pathText(path: JsonElement): String = path.jsonArray.joinToString(PATH_SEPARATOR) { ServerWorld.display(it) }

fun JsonObject.text(field: String): String? = this[field]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content

fun randomId(): String = UUID.randomUUID().toString()

fun urlEncode(text: String): String = URLEncoder.encode(text, Charsets.UTF_8)
