// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import io.github.ertyio.suiterol.core.entitygraph.PortableValue
import io.github.ertyio.suiterol.features.portability.domain.HeaderReader
import io.github.ertyio.suiterol.features.portability.domain.IssueSink
import io.github.ertyio.suiterol.features.portability.domain.PackageIssue
import io.github.ertyio.suiterol.features.portability.domain.ReferenceResolver
import io.github.ertyio.suiterol.features.portability.domain.YamlEntry
import io.github.ertyio.suiterol.features.portability.domain.YamlList
import io.github.ertyio.suiterol.features.portability.domain.YamlMap
import io.github.ertyio.suiterol.features.portability.domain.YamlScalar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

/** The line where the references of a header key are reported (spec 016 T03, review F5). */
class HeaderReaderTest {
    private val path = "pnjs/Elira.md"
    private val puerto = EntityRef(EntityType.LOCATION, Uuid.parse("0197a000-0000-7000-8000-000000000002"))

    private val resolver =
        object : ReferenceResolver {
            override fun entity(
                text: String,
                from: String,
            ): EntityRef? = if (text == "Puerto Gris") puerto else null

            override fun image(
                text: String,
                from: String,
            ): Uuid? = null
        }

    private val keys =
        listOf(
            PortableKey("frecuenta", PortableKind.REFERENCE_LIST, help = "-"),
            PortableKey("origen", PortableKind.REFERENCE, help = "-"),
        )

    private fun read(vararg entries: YamlEntry): Pair<Map<String, PortableValue>, IssueSink> {
        val sink = IssueSink()
        val values = HeaderReader(path, sink, resolver) { it.name }.read(keys, YamlMap(entries.toList(), 1))
        return values to sink
    }

    private fun scalar(
        text: String,
        line: Int,
    ) = YamlScalar(text, quoted = false, line = line)

    @Test
    fun `a block list reports its references at the line of its key`() {
        val list = YamlList(listOf(scalar("Puerto Gris", 4), scalar("Faro viejo", 5)), 4)
        val (values, sink) = read(YamlEntry("frecuenta", 3, list))

        assertEquals(
            listOf(PackageIssue(path, 3, "no existe «Faro viejo»; no se crea el vínculo")),
            sink.report().warnings,
        )
        val items = values.getValue("frecuenta") as PortableValue.Items
        assertEquals(listOf(PortableValue.Reference(puerto, 3)), items.values)
    }

    @Test
    fun `a single reference keeps its own line`() {
        val (values, sink) =
            read(
                YamlEntry("origen", 3, scalar("Faro viejo", 3)),
                YamlEntry("frecuenta", 6, scalar("Puerto Gris", 6)),
            )

        assertEquals(
            listOf(PackageIssue(path, 3, "no existe «Faro viejo»; no se crea el vínculo")),
            sink.report().warnings,
        )
        assertEquals(
            listOf(PortableValue.Reference(puerto, 6)),
            (values.getValue("frecuenta") as PortableValue.Items).values,
        )
    }
}
