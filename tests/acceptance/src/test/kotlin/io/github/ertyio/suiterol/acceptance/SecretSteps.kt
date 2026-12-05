// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.JsonNull
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Steps of `secret-part.feature` and generic reads by type (contracts: plan 005 §2.5). */
class SecretSteps {
    @Dado("que el elemento de tipo {string} {string} tiene la parte secreta {string}")
    fun givenSecret(
        type: String,
        key: String,
        secret: String,
    ) {
        setSecret(secret, type, key)
        assertEquals(200, world().status, "setup of the secret part failed: ${world().body}")
    }

    @Dado("que el elemento de tipo {string} {string} tiene la descripción {string}")
    fun givenDescription(
        type: String,
        key: String,
        description: String,
    ) {
        patchEntity(Kind.ofSpanish(type), key, jsonObject("description" to description))
        assertEquals(200, world().status, "setup of the description failed: ${world().body}")
    }

    @Cuando("indico la parte secreta {string} del elemento de tipo {string} {string}")
    fun setSecret(
        secret: String,
        type: String,
        key: String,
    ) = patchEntity(Kind.ofSpanish(type), key, jsonObject("secret" to secret))

    @Cuando("indico una parte secreta de {int} caracteres en el elemento de tipo {string} {string}")
    fun setLongSecret(
        length: Int,
        type: String,
        key: String,
    ) = setSecret("s".repeat(length), type, key)

    @Cuando("borro la parte secreta del elemento de tipo {string} {string}")
    fun clearSecret(
        type: String,
        key: String,
    ) = patchEntity(Kind.ofSpanish(type), key, jsonObject("secret" to JsonNull))

    @Cuando("cambio la descripción del elemento de tipo {string} {string} a {string}")
    fun changeDescription(
        type: String,
        key: String,
        description: String,
    ) = patchEntity(Kind.ofSpanish(type), key, jsonObject("description" to description))

    @Cuando("consulto el elemento de tipo {string} {string}")
    fun getEntity(
        type: String,
        key: String,
    ) {
        val kind = Kind.ofSpanish(type)
        world().get(world().campaignPath(kind.path, world().entityId(kind.key, key)))
    }

    @Entonces("la respuesta no contiene el texto {string}")
    fun responseLacksText(text: String) = assertFalse(text in world().body, "'$text' found in ${world().body}")
}
