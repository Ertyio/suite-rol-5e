// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class OpenApiToolTest {
    private val committed: Path =
        Path.of(System.getProperty("user.dir")).resolve("../../openapi/openapi.json").normalize()

    @Test
    fun generationIsDeterministic() {
        assertEquals(generateOpenApi(), generateOpenApi())
    }

    @Test
    fun describesSystemInfoAndTheProblemDetail() {
        val doc = generateOpenApi()
        assertContains(doc, "\"/api/system/info\"")
        assertContains(doc, "\"application/problem+json\"")
        assertContains(doc, "\"404\"")
    }

    @Test
    fun committedContractMatchesTheRoutes() {
        assertNull(openApiDrift(Files.readString(committed), generateOpenApi()))
    }

    @Test
    fun modifiedContractFailsNamingTheFileAndTheUpdateTask() {
        val tampered = Files.readString(committed).replace("\"200\"", "\"201\"")
        val message = assertNotNull(openApiDrift(tampered, generateOpenApi()))
        assertContains(message, "openapi/openapi.json")
        assertContains(message, "openApiUpdate")
    }

    @Test
    fun missingContractFailsNamingTheFileAndTheUpdateTask() {
        val message = assertNotNull(openApiDrift(null, generateOpenApi()))
        assertContains(message, "openapi/openapi.json")
        assertContains(message, "openApiUpdate")
    }
}
