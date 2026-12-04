// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.After
import io.cucumber.java.es.Cuando
import io.cucumber.java.es.Dado
import io.cucumber.java.es.Entonces
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SystemInfoSteps {
    private val world get() = world()

    @After
    fun tearDown() {
        ServerWorld.current?.stop()
    }

    @Dado("que el servidor está en marcha")
    fun serverIsRunning() = ServerWorld().start()

    @Cuando("consulto la información del sistema")
    fun requestSystemInfo() = world.get("/api/system/info")

    @Cuando("hago una petición GET a {string}")
    fun requestGet(path: String) = world.get(path)

    @Entonces("la respuesta tiene el estado {int}")
    fun statusIs(status: Int) = assertEquals(status, world.response?.status?.value, "body: " + world.body)

    @Entonces("el nombre de la aplicación es {string}")
    fun appNameIs(name: String) = assertEquals(name, jsonField("name"))

    @Entonces("la versión es la versión de compilación")
    fun versionIsBuildVersion() = assertEquals(world.expectedVersion, jsonField("version"))

    @Entonces("el tipo de contenido es {string}")
    fun contentTypeIs(type: String) {
        val header = assertNotNull(world.response?.headers?.get("Content-Type"))
        assertEquals(type, header.substringBefore(';').trim())
    }

    @Entonces("el cuerpo contiene los campos {string}, {string} y {string}")
    fun bodyHasFields(
        a: String,
        b: String,
        c: String,
    ) {
        val keys = Json.parseToJsonElement(world.body).jsonObject.keys
        assertTrue(keys.containsAll(listOf(a, b, c)), "body fields $keys lack some of $a, $b, $c")
    }

    private fun jsonField(name: String): String =
        Json
            .parseToJsonElement(world.body)
            .jsonObject
            .getValue(name)
            .jsonPrimitive.content
}
