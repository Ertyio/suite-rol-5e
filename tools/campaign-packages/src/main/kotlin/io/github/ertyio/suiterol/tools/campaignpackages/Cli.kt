// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.io.IOException
import java.nio.file.Path
import kotlin.system.exitProcess

private const val FAILURE = 1

/**
 * The command line of the two Gradle tasks: `pack <folder> <zip>` and
 * `generate <profile> <seed> <counts> <zip> <overwrite>` (an empty `<counts>` keeps the profile's).
 * A wrong value ends with a message that lists the valid ones, never with a stack trace.
 */
fun main(args: Array<String>) {
    try {
        when (args.firstOrNull()) {
            "pack" -> pack(args.drop(1))
            "generate" -> generate(args.drop(1))
            else -> throw IllegalArgumentException("Unknown command '${args.firstOrNull()}'. Valid: pack, generate.")
        }
    } catch (error: IllegalArgumentException) {
        System.err.println("Error: ${error.message}")
        exitProcess(FAILURE)
    } catch (error: IOException) {
        System.err.println("Error: cannot read or write '${error.message}' (${error.javaClass.simpleName}).")
        exitProcess(FAILURE)
    }
}

private fun pack(args: List<String>) {
    require(args.size == PACK_ARGUMENTS) { "Usage: pack <folder> <zip>." }
    val (folder, zip) = args
    val files = CampaignPacker.read(Path.of(folder))
    val target = Path.of(zip)
    PackageWriter.save(PackageWriter.zip(files), target, overwrite = true)
    println("Packed ${files.size} files into $target")
    print(PackageStats.report(files))
}

private fun generate(args: List<String>) {
    require(args.size == GENERATE_ARGUMENTS) { "Usage: generate <profile> <seed> <counts> <zip> <overwrite>." }
    val values = args.iterator()
    val profileText = values.next()
    val seedText = values.next()
    val countsText = values.next()
    val zip = values.next()
    val overwriteText = values.next()
    val profile = parseProfile(profileText)
    val seed = seedText.toLongOrNull() ?: throw IllegalArgumentException("The seed '$seedText' is not an integer.")
    val counts = profile.counts + parseCounts(countsText)
    val overwrite =
        when (overwriteText) {
            "true" -> true
            "false" -> false
            else -> throw IllegalArgumentException("-Poverwrite is 'true' or 'false', not '$overwriteText'.")
        }
    val started = System.nanoTime()
    val files = CampaignGenerator.generate(GeneratorParameters(seed, counts))
    val bytes = PackageWriter.zip(files)
    PackageWriter.save(bytes, Path.of(zip), overwrite)
    val millis = (System.nanoTime() - started) / NANOS_PER_MILLI
    println("Generated ${files.size} files (${bytes.size} bytes) in $millis ms: $zip")
    print(PackageStats.report(files))
}

private const val PACK_ARGUMENTS = 2
private const val GENERATE_ARGUMENTS = 5
private const val NANOS_PER_MILLI = 1_000_000L

private fun parseProfile(text: String): Profile =
    Profile.entries.firstOrNull { it.name.equals(text, ignoreCase = true) }
        ?: throw IllegalArgumentException(
            "Unknown profile '$text'. Valid: ${Profile.entries.joinToString { it.name.lowercase() }}.",
        )

private fun parseCounts(text: String): Map<PackageFolder, Int> {
    val counts = LinkedHashMap<PackageFolder, Int>()
    for (part in text.split(',').filter { it.isNotBlank() }) {
        val (name, number) = part.split('=', limit = 2).let { it[0].trim() to it.getOrNull(1)?.trim() }
        val folder =
            PackageFolder.entries.firstOrNull { it.folder == name }
                ?: throw IllegalArgumentException(
                    "Unknown folder '$name' in -Pcounts. Valid: ${PackageFolder.entries.joinToString { it.folder }}.",
                )
        counts[folder] =
            number?.toIntOrNull()
                ?: throw IllegalArgumentException("The count of '$name' is not an integer: '${number.orEmpty()}'.")
    }
    return counts
}
