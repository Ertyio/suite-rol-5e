// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.features.portability.domain.FormatDeclarations
import io.github.ertyio.suiterol.features.portability.domain.FormatDocuments
import java.nio.file.Files
import java.nio.file.Path
import kotlin.system.exitProcess

/** Folder and task names, repeated in every failure message (spec 013 FR-012). */
const val FORMAT_DIR = "format/v2"
const val FORMAT_UPDATE_TASK = "formatUpdate"
const val FORMAT_FILE_NAME = "FORMATO.md"
const val SCHEMA_FILE_NAME = "esquema.json"

/** The two documents of the current format (version 2) as the contributors of the real composition generate them. */
class FormatFiles(
    val description: String,
    val schema: String,
)

/** Builds the documents from the contributors of the real composition (the same ones an export uses). */
fun generateFormatFiles(): FormatFiles {
    val dataDir = Files.createTempDirectory("suite-rol-5e-format")
    try {
        Composition(dataDir).use { composition ->
            val campaign = composition.campaigns.create("Formato", null).id
            return composition.run(campaign.value) { context ->
                val documents =
                    FormatDocuments(
                        FormatDeclarations(context.contributors, context.packageEntries),
                        composition.frontMatter,
                    )
                FormatFiles(documents.description(), documents.schema())
            }
        }
    } finally {
        dataDir.toFile().deleteRecursively()
    }
}

/** Returns null when the files of [folder] equal [generated]; otherwise the message that makes the check fail. */
fun formatDrift(
    folder: Path,
    generated: FormatFiles,
): String? {
    val committed =
        listOf(FORMAT_FILE_NAME to generated.description, SCHEMA_FILE_NAME to generated.schema).map { (name, text) ->
            val file = folder.resolve(name)
            Triple(name, text, if (Files.exists(file)) Files.readString(file) else null)
        }
    val wrong = committed.filter { (_, text, current) -> current != text }.map { it.first }
    return if (wrong.isEmpty()) {
        null
    } else {
        "$FORMAT_DIR/${wrong.joinToString(", ")} is missing or out of date with the contributors (format drift). " +
            "Run ./gradlew $FORMAT_UPDATE_TASK and commit the result."
    }
}

/** Entry point of the Gradle tasks: `generate <folder>` writes the documents, `check <folder>` compares them. */
fun main(args: Array<String>) {
    val folder = Path.of(args[1])
    val generated = generateFormatFiles()
    when (args[0]) {
        "generate" -> {
            Files.createDirectories(folder)
            Files.writeString(folder.resolve(FORMAT_FILE_NAME), generated.description)
            Files.writeString(folder.resolve(SCHEMA_FILE_NAME), generated.schema)
        }

        "check" -> {
            formatDrift(folder, generated)?.let {
                System.err.println(it)
                exitProcess(1)
            }
        }

        else -> {
            error("Unknown command ${args[0]}")
        }
    }
}
