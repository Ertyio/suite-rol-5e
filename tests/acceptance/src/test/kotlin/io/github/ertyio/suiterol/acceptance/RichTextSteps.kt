// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals

/**
 * Steps of `rich-texts.feature`: long texts are stored exactly as sent (Markdown or not) and may span lines,
 * so they come as doc strings (contracts: plan 006 §2.6, spec 006 FR-014, FR-015).
 */
class RichTextSteps {
    @Dado("que existe el PNJ {string} con la descripción:")
    fun npcExistsWithDescription(
        name: String,
        description: String,
    ) = givenEntity(Kind.NPC, jsonObject("name" to name, "description" to description))

    @Dado("que existe la información con el título {string} y el texto:")
    fun informationExistsWithText(
        title: String,
        text: String,
    ) = createWithText(title, text, assertCreated = true)

    @Cuando("creo la información con el título {string} y el texto:")
    fun createInformationWithText(
        title: String,
        text: String,
    ) = createWithText(title, text, assertCreated = false)

    @Entonces("el campo {string} de la respuesta es el texto:")
    fun fieldIsText(
        field: String,
        expected: String,
    ) = assertEquals(
        expected,
        world()
            .json.jsonObject
            .getValue(field)
            .jsonPrimitive.content,
        "field '$field'",
    )

    private fun createWithText(
        title: String,
        text: String,
        assertCreated: Boolean,
    ) {
        val w = world()
        w.post(w.campaignPath("information"), jsonObject("title" to title, "text" to text))
        if (w.status == 201) {
            val item = w.json.jsonObject
            w.remember(
                "information",
                jsonObject("id" to item.getValue("id"), "name" to item.getValue("displayName")),
            )
        }
        if (assertCreated) assertEquals(201, w.status, "setup of information failed: ${w.body}")
    }
}
