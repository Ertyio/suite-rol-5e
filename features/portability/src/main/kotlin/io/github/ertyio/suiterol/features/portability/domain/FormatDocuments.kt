// SPDX-License-Identifier: AGPL-3.0-or-later
// Detekt thresholds are tuned for application code; this file is a format table or a parser.
@file:Suppress("MaxLineLength", "TooManyFunctions")

package io.github.ertyio.suiterol.features.portability.domain

import io.github.ertyio.suiterol.core.entitygraph.PackageEntry
import io.github.ertyio.suiterol.core.entitygraph.PortableKey
import io.github.ertyio.suiterol.core.entitygraph.PortableKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The documents that describe the current format (spec 013 FR-012, version 2 from spec 014): `esquema.json`, a JSON Schema of the headers, and
 * `FORMATO.md`, the description in Spanish, both generated from the keys and sections the contributors declare. The
 * examples of `FORMATO.md` are the export of [FormatSample]. The same declarations give the same documents.
 */
class FormatDocuments(
    private val declarations: FormatDeclarations,
    private val frontMatter: FrontMatter,
) {
    private val json = Json { prettyPrint = true }

    /** `esquema.json`: JSON Schema 2020-12, one `$defs` per `tipo` plus `Campaña.md`. */
    fun schema(): String {
        val defs =
            buildJsonObject {
                put(CAMPAIGN_DEF, campaignDef())
                for (folder in declarations.entries) put(folder.tipo, entityDef(folder))
            }
        val root =
            buildJsonObject {
                put("\$schema", SCHEMA_URI)
                put(
                    "title",
                    "Cabecera de los ficheros de un paquete de campaña (formato ${PackageLayout.FORMAT_VERSION})",
                )
                put(
                    "description",
                    "Cada fichero .md empieza por una cabecera YAML; este esquema describe sus claves. " +
                        "Una clave desconocida no es un error: se ignora con un aviso. " +
                        "En el cuerpo, una mención es un enlace Markdown cuyo texto es el que muestra " +
                        "(sigue al nombre si es igual a él, o es un texto propio) y un alias es [texto]{.alias}.",
                )
                putJsonArray("oneOf") {
                    add(ref(CAMPAIGN_DEF))
                    declarations.entries.forEach { add(ref(it.tipo)) }
                }
                put("\$defs", defs)
            }
        return json.encodeToString(JsonElement.serializer(), root) + "\n"
    }

    /** `FORMATO.md`: the description of the format with one example per type. */
    fun description(): String {
        val files = PackageRenderer(declarations, frontMatter).render(FormatSample.model(declarations.entries))

        fun example(entry: PackageEntry): String =
            checkNotNull(files.first { it.entity == FormatSample.exampleOf(entry) }.text)
        return buildString {
            append(INTRODUCTION)
            append(layoutText())
            append(FormatGuide.CHOOSING)
            append(RULES)
            append("\n## Campaña.md\n\n")
            append(keyTable(CampaignFile.KEYS))
            append(
                "\nEl cuerpo de `Campaña.md` tiene `## Descripción` (la descripción de la campaña) y `## Índice` (generado).\n",
            )
            for (folder in declarations.entries) append(typeText(folder, example(folder)))
            append("\n### Ejemplo de `Campaña.md`\n\n").append(
                fence(
                    files
                        .first {
                            it.path ==
                                PackageLayout.CAMPAIGN_FILE
                        }.text
                        .orEmpty(),
                ),
            )
            append(FormatGuide.MINIMAL)
        }
    }

    private fun layoutText(): String =
        buildString {
            append(
                "\n## Estructura del paquete\n\nUn `.zip` con estos ficheros; una carpeta sin nada que guardar no se incluye.\n\n",
            )
            append(
                "- `${PackageLayout.CAMPAIGN_FILE}`, `${PackageLayout.FORMAT_FILE}` y `${PackageLayout.SCHEMA_FILE}` en la raíz.\n",
            )
            for (folder in declarations.entries) {
                append("- `${folder.folder}/`: un `.md` por ${folder.noun} (`tipo: ${folder.tipo}`).\n")
            }
            append(
                "- `${PackageLayout.IMAGES_FOLDER}/`: cada imagen con sus bytes originales y la extensión de su formato.\n",
            )
        }

    private fun typeText(
        folder: PackageEntry,
        example: String,
    ): String =
        buildString {
            append("\n## `tipo: ${folder.tipo}` (carpeta `${folder.folder}/`)\n\n")
            append(
                "Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):\n\n",
            )
            val keys = declarations.keys(folder.type)
            append(keyTable(keys))
            for (key in keys.filter { it.entry.isNotEmpty() }) {
                append("\nCampos de cada entrada de `${key.name}`:\n\n").append(keyTable(key.entry))
            }
            append("\nSecciones del cuerpo, en este orden:\n\n")
            val sections = declarations.sections(folder.type)
            if (sections.isEmpty()) append("- ninguna\n")
            for (section in sections) {
                val label =
                    if (section.heading.isEmpty()) {
                        "el texto, sin encabezado"
                    } else {
                        "`${MarkdownBody.headingLine(
                            section.heading,
                        )}`"
                    }
                val plain = if (section.field == null && !section.copies) NO_MENTIONS else ""
                append("- $label: ${section.help}$plain\n")
            }
            append("- `${MarkdownBody.headingLine(PackageLayout.LINKS_HEADING)}`: generada; se ignora al importar.\n")
            append("\n### Ejemplo de `tipo: ${folder.tipo}`\n\n").append(fence(example))
        }

    private fun keyTable(keys: List<PortableKey>): String =
        buildString {
            append("| Clave | Tipo | Obligatoria | Valores | Descripción |\n|---|---|---|---|---|\n")
            for (key in keys) {
                val values = if (key.choices.isEmpty()) "" else key.choices.joinToString(", ") { "`$it`" }
                val required = if (key.required) "sí" else "no"
                append(
                    "| `${key.name}` | ${kindLabel(key)} | $required | $values | ${key.help.replace("|", "\\|")} |\n",
                )
            }
        }

    private fun kindLabel(key: PortableKey): String =
        when (key.kind) {
            PortableKind.TEXT -> "texto"
            PortableKind.LONG_TEXT -> "texto largo"
            PortableKind.FLAG -> "sí o no (`true`/`false`)"
            PortableKind.MOMENT -> "fecha ISO 8601 en UTC"
            PortableKind.CHOICE -> "uno de los valores"
            PortableKind.REFERENCE -> "referencia"
            PortableKind.IMAGE -> "imagen"
            PortableKind.TEXT_LIST -> "lista de textos"
            PortableKind.REFERENCE_LIST -> "lista de referencias"
            PortableKind.ENTRY_LIST -> "lista de entradas"
        }

    private fun fence(text: String): String = "```markdown\n${text.trimEnd('\n')}\n```\n"

    private fun ref(name: String): JsonObject = buildJsonObject { put("\$ref", "#/\$defs/$name") }

    private fun campaignDef(): JsonObject =
        buildJsonObject {
            put("title", "Cabecera de ${PackageLayout.CAMPAIGN_FILE}")
            put("type", "object")
            putJsonObject("properties") {
                for (key in CampaignFile.KEYS) {
                    if (key.name == "formato") {
                        putJsonObject(key.name) {
                            put("type", "integer")
                            put("minimum", 1)
                            put("description", key.help)
                        }
                    } else {
                        put(key.name, propertyOf(key))
                    }
                }
            }
            putJsonArray(
                "required",
            ) { CampaignFile.KEYS.filter { it.required }.forEach { add(JsonPrimitive(it.name)) } }
        }

    private fun entityDef(folder: PackageEntry): JsonObject {
        val keys = declarations.keys(folder.type)
        return buildJsonObject {
            put("title", "Cabecera de un fichero de tipo ${folder.tipo}")
            put("type", "object")
            putJsonObject("properties") {
                putJsonObject("id") {
                    put("type", "string")
                    put("format", "uuid")
                    put("description", "Id de la entidad (UUID); si falta, la importación crea uno nuevo.")
                }
                putJsonObject("tipo") {
                    put("const", folder.tipo)
                    put("description", "Tipo de la entidad; debe coincidir con la carpeta.")
                }
                for (key in keys) put(key.name, propertyOf(key))
            }
            putJsonArray("required") {
                add(JsonPrimitive("tipo"))
                keys.filter { it.required }.forEach { add(JsonPrimitive(it.name)) }
            }
        }
    }

    private fun propertyOf(key: PortableKey): JsonObject =
        buildJsonObject {
            when (key.kind) {
                PortableKind.TEXT, PortableKind.LONG_TEXT, PortableKind.REFERENCE, PortableKind.IMAGE -> {
                    put("type", "string")
                }

                PortableKind.FLAG -> {
                    put("type", "boolean")
                }

                PortableKind.MOMENT -> {
                    put("type", "string")
                    put("format", "date-time")
                }

                PortableKind.CHOICE -> {
                    put("type", "string")
                    putJsonArray("enum") { key.choices.forEach { add(JsonPrimitive(it)) } }
                }

                PortableKind.TEXT_LIST -> {
                    put("type", "array")
                    putJsonObject("items") { put("type", "string") }
                }

                PortableKind.REFERENCE_LIST -> {
                    put("type", "array")
                    put(
                        "items",
                        JsonObject(
                            mapOf(
                                "anyOf" to JsonArray(listOf(buildJsonObject { put("type", "string") }, entryOf(key))),
                            ),
                        ),
                    )
                }

                PortableKind.ENTRY_LIST -> {
                    put("type", "array")
                    put("items", entryOf(key))
                }
            }
            put("description", key.help)
        }

    private fun entryOf(key: PortableKey): JsonObject =
        buildJsonObject {
            put("type", "object")
            putJsonObject("properties") { for (field in key.entry) put(field.name, propertyOf(field)) }
            putJsonArray("required") { key.entry.filter { it.required }.forEach { add(JsonPrimitive(it.name)) } }
        }

    private companion object {
        const val SCHEMA_URI = "https://json-schema.org/draft/2020-12/schema"
        const val CAMPAIGN_DEF = "campana"
        const val NO_MENTIONS = " No admite menciones: un enlace se queda escrito como texto."

        val INTRODUCTION =
            """
            # Formato de paquete de campaña (versión ${PackageLayout.FORMAT_VERSION})

            Este documento describe el formato de los paquetes `.zip` que exporta e importa la aplicación. Una campaña es
            una carpeta de ficheros Markdown con una cabecera YAML, para leerla y editarla en cualquier editor. Quien
            quiera traducir una campaña existente a este formato (a mano o con una herramienta) puede hacerlo con este
            documento y con `esquema.json`, un JSON Schema de las cabeceras. Los dos son iguales en todas las
            exportaciones de una misma versión de la aplicación.

            """.trimIndent() + "\n"

        val RULES =
            """

            ## Nombres de fichero

            - Cada fichero se llama como su entidad: `<nombre>.md`. Una información usa su título o, si no lo tiene, las
              primeras palabras de su texto (hasta 60 caracteres, cortadas en una palabra).
            - Si dos ficheros de una carpeta se llamarían igual (sin distinguir mayúsculas), cada uno toma su
              distintivo: `<nombre> (<distintivo>).md`; si aún se repite, se añade ` (2)`, ` (3)`… por orden de id.
            - Los caracteres no válidos en Windows, macOS o Linux (`\ / : * ? " < > |` y los de control) se sustituyen
              por `-`; se quitan los puntos y espacios del principio y del final y el nombre se corta a 100 caracteres.
              Un nombre que se queda vacío es `sin nombre`.

            ## Cabecera

            - La cabecera YAML va entre dos líneas `---` al principio del fichero. `id` es el UUID de la entidad (si falta,
              la importación crea una entidad nueva) y `tipo` dice qué es (`pj`, `pnj`, `ubicacion`, `organizacion`,
              `informacion`, `clase`, `concepto`, `objeto`); debe coincidir con la carpeta.
            - Las claves están en español; una clave sin valor se deja fuera, y un sí/no falso también (salvo `activo`).
            - Los valores enumerados son las etiquetas de la interfaz en minúsculas, con `_` para los espacios.
            - Las fechas son ISO 8601 en UTC (`2026-12-08T10:00:00Z`). Si falta `creado` o `modificado`, se usa la hora de
              importar.
            - Una referencia (a una ubicación, una clase, un PJ, una imagen…) es la ruta del fichero desde la raíz del
              paquete (`pnjs/Elira.md`); la importación acepta también una ruta relativa al fichero (`../pnjs/Elira.md`) o
              el id de la entidad. Una referencia a algo que no está en el paquete es un aviso: el vínculo no se crea.
            - Cada vínculo y cada relación se escribe una vez, en la cabecera de su origen. Cuando un PJ destaca un vínculo,
              se escribe como una entrada con `destino` y `destacada_por`.
            - Cada entrada de una lista de vínculos (`conoce`, `frecuenta`, `miembro_de`, `opera_en`, `sobre`, `clases`,
              `especializacion_de`, `actitudes`, `relaciones`) empieza por `id`, el UUID del vínculo. Si falta (o la entrada es solo una ruta), la
              importación crea uno; un `id` repetido en el paquete es un error de los ficheros que lo tienen.
            - `tiene` (en el fichero de un PJ o un PNJ, hacia un objeto) y `esta_en` (en el fichero de un objeto, hacia una
              ubicación) admiten además `cantidad` y `unidad`, ambas opcionales. La `cantidad` es un número decimal mayor
              que cero, con punto, de hasta 12 cifras antes del punto y 6 después; se conserva tal cual se escribe
              (`2.50` sigue siendo `2.50`). La `unidad` es un texto de 1 a 20 caracteres.

            ## Cuerpo

            - Cada texto libre es una sección con un encabezado de nivel 2 (`## Descripción`), en el orden de la ficha. El
              texto de una información no lleva encabezado. El secreto va en su propia sección, `## Secreto (solo DM)`.
            - Cada tipo tiene solo las secciones de su lista («Secciones del cuerpo»). Un encabezado que no está en ella no
              abre una sección: se queda, sin aviso, como texto de la sección anterior. Por eso un secreto escrito en un
              tipo sin `## Secreto (solo DM)` acabaría en la sección de antes.
            - Una línea de un texto que sea igual a un encabezado del formato se escribe con una `\` delante para que no se
              lea como encabezado; la importación quita esa `\`.
            - Con retrato, el cuerpo empieza por `![Retrato](ruta)` para que los editores lo muestren; la importación lo
              ignora (el retrato es la clave `retrato`).
            - Una mención de otra entidad es un enlace Markdown relativo cuyo texto es el que la mención muestra.
              Al importar, en las secciones que admiten menciones, un enlace a un fichero de entidad del paquete, o a un enlace que lleve el id de una entidad
              del paquete en lugar de su ruta, vuelve a ser una mención; cualquier otro enlace se queda como está. Una
              mención a algo ausente queda como texto, con un aviso. Hay dos clases de mención:
              - Si el texto del enlace es el nombre de la entidad (sin distinguir mayúsculas ni tildes), la mención
                sigue al nombre: si la entidad cambia de nombre, la mención lo muestra. Ejemplo:
                `[Elira](../pnjs/Elira.md)`.
              - Si el texto es otro, la mención muestra ese texto propio aunque la entidad cambie de nombre. Ejemplo:
                `[la herrera](../pnjs/Elira.md)`.
            - Un alias es una palabra o frase de un texto con la que se conoce a la entidad, escrita
              `[la Hermandad]{.alias}`. Puede llevar negrita dentro (`[la **Hermandad**]{.alias}`), no una mención, y
              en el alias se escriben con `\` delante un `]` o una `\`. La importación lo conserva tal cual; la
              aplicación busca la entidad por él. Una marca de alias vacía no es un alias.
            - El conocimiento común de una ubicación, una organización, una clase o un concepto es la sección `## Conocimiento común`.
              Un PJ con copias tiene la lista `sabe` en la cabecera (origen, nombre del origen cuando se copió, fecha de
              copia) y la sección `## Lo que sabe` con una subsección `### [Nombre](ruta)` por copia. Si el origen ya no
              existe, la entrada lleva `origen_id` en vez de `origen` y la subsección solo el nombre. Si una copia ya no
              coincide con su origen no se escribe: se calcula al importar.
            - Cada fichero termina con `## Vínculos (generado: se ignora al importar)`, que lista como enlaces cada vínculo
              y relación de la entidad, en los dos sentidos, y los ficheros que la mencionan, una por línea:
              `- <lectura>: [Nombre (distintivo)](ruta)`. Una relación libre sin etiqueta inversa se lee en el fichero de
              su destino como en la aplicación: `- [Elira](Elira.md) → hermana de`. Se ignora al importar.

            ## Qué hace la importación

            - **Acepta** todo lo que dice el paquete, editado a mano o no: textos, claves, vínculos y relaciones. Un fichero
              sin `id` es una entidad nueva; un fichero que falta es una entidad que no existe. Siempre crea una campaña
              nueva (si ya hay una con ese nombre, `<nombre> (importada)`, `(importada 2)`…). Lee las versiones 1 y 2 del
              formato; la 2 añade el tipo `concepto` (carpeta `conceptos/`), la descripción de las clases, la clave
              `especializacion_de` de una clase y el tipo `objeto` (carpeta `objetos/`).
            - **Ignora con aviso**: una clave desconocida, un fichero fuera de la estructura o que no sea `.md` en una
              carpeta de entidades, una referencia a algo ausente, dos imágenes con los mismos bytes (se importa una) y
              `alcance: parcial`.
            - **Ignora sin aviso**: la sección de vínculos generada, la línea del retrato, `FORMATO.md` y `esquema.json`.
            - **Rechaza** (no se crea nada, y se listan todos los errores con fichero y línea): un fichero que no es `.zip`
              o está dañado, la falta de `Campaña.md`, una versión del formato más nueva, una cabecera que no es YAML
              válido, una clave obligatoria que falta o un valor no admitido, dos ficheros con el mismo id, dos entidades
              de un tipo con el mismo nombre y distintivo, una clase que es especialización de sí misma o de algo que no
              es una clase, especializaciones que forman un ciclo, un `sobre` que apunta a un tipo que no admite, un
              bloque de conocimiento común de más de 20 000 caracteres, una `cantidad` que no es válida o una `unidad` de
              más de 20 caracteres, un `tiene` que no apunta a un objeto o está en un fichero que no es de un PJ ni de un
              PNJ, un `esta_en` que no apunta a una ubicación, dos entradas de `tiene` o de `esta_en` para el mismo par, una imagen que no es PNG, JPEG o WebP o pasa de
              10 MB, una ruta que sale del paquete y un paquete de más de 1 GB.
            """.trimIndent() + "\n"
    }
}
