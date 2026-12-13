// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** FR-013 to FR-015: the generator of synthetic campaigns. */
class CampaignGeneratorTest {
    /** The SHA-256 of the `small` package of seed 42 (paths and contents). */
    private val smallSeed42Sha256 = "ccd34af73015a6bb51460e2889b0d9c66c31a13a1e200b9cf1a44b182d301db3"

    private val minimum = PackageFolder.entries.associateWith { 3 }

    private fun generate(
        seed: Long,
        counts: Map<PackageFolder, Int> = Profile.SMALL.counts,
    ) = CampaignGenerator.generate(GeneratorParameters(seed, counts))

    private fun countOf(
        files: Map<String, String>,
        folder: PackageFolder,
    ) = files.keys.count { it.startsWith(folder.folder + "/") && it.endsWith(".md") }

    private fun sha256(files: Map<String, String>): String {
        val digest = MessageDigest.getInstance("SHA-256")
        for ((path, text) in files) {
            digest.update(path.toByteArray(Charsets.UTF_8))
            digest.update(0)
            digest.update(text.toByteArray(Charsets.UTF_8))
            digest.update(0)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    // --- FR-013: counts ---

    @Test
    fun `small and medium hold the entities of their profile and the campaign file`() {
        for (profile in listOf(Profile.SMALL, Profile.MEDIUM)) {
            val files = generate(1, profile.counts)
            for (folder in PackageFolder.entries) {
                assertEquals(
                    profile.counts.getValue(folder),
                    countOf(files, folder),
                    "${profile.name} ${folder.folder}/",
                )
            }
            assertTrue("Campaña.md" in files, profile.name)
            assertEquals(profile.counts.values.sum() + 1, files.size, profile.name)
        }
    }

    @Test
    fun `the number of each type is adjustable`() {
        val files = generate(1, Profile.SMALL.counts + (PackageFolder.PNJS to 30) + (PackageFolder.OBJETOS to 3))
        assertEquals(30, countOf(files, PackageFolder.PNJS))
        assertEquals(3, countOf(files, PackageFolder.OBJETOS))
        assertEquals(Profile.SMALL.counts.getValue(PackageFolder.CLASES), countOf(files, PackageFolder.CLASES))
    }

    @Test
    fun `fewer than three of a type is refused naming the type`() {
        val error = assertFailsWith<IllegalArgumentException> { generate(1, minimum + (PackageFolder.CLASES to 2)) }
        assertTrue("clases" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `more than 20000 of a type is refused naming the type`() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                generate(
                    1,
                    minimum + (PackageFolder.CONCEPTOS to 20_001),
                )
            }
        assertTrue("conceptos" in error.message.orEmpty(), error.message)
    }

    @Test
    fun `counts that leave a folder out are refused naming the folder`() {
        val error = assertFailsWith<IllegalArgumentException> { generate(1, minimum - PackageFolder.OBJETOS) }
        assertTrue("objetos" in error.message.orEmpty(), error.message)
    }

    // --- FR-014: determinism ---

    private fun contentsOf(files: Map<String, String>): Map<String, String> =
        (files - CAMPAIGN_FILE).mapValues { (_, text) ->
            text.replace(UUID, "<id>").replace(Regex("""\d{4}-\d{2}-\d{2}T[\d:.]+Z"""), "<date>")
        }

    @Test
    fun `the same seed and counts give the same package, in the same order`() {
        val first = generate(42)
        val second = generate(42)
        assertEquals(first, second)
        assertEquals(first.keys.toList(), second.keys.toList())
        assertEquals(first.keys.sorted(), first.keys.toList(), "paths are sorted")
    }

    @Test
    fun `another seed gives another package with the same counts`() {
        val first = generate(42)
        val other = generate(43)
        // `Campaña.md` names the seed, so it would differ in any case; ids and dates are left out for the same reason.
        assertNotEquals(contentsOf(first), contentsOf(other))
        for (folder in PackageFolder.entries) assertEquals(countOf(first, folder), countOf(other, folder))
    }

    @Test
    fun `the small package of seed 42 has the committed hash on every machine`() {
        assertEquals(smallSeed42Sha256, sha256(generate(42)))
    }

    // --- FR-015: contents ---

    @Test
    fun `a small package holds every case of FR-015`() {
        for (seed in 1L..10L) {
            val missing = missingCoverage(generate(seed))
            assertTrue(missing.isEmpty(), "missing at small, seed $seed:\n" + missing.joinToString("\n"))
        }
    }

    @Test
    fun `a package of three of each type holds every case of FR-015`() {
        for (seed in 1L..10L) {
            val missing = missingCoverage(generate(seed, minimum))
            assertTrue(missing.isEmpty(), "missing at the minimum counts, seed $seed:\n" + missing.joinToString("\n"))
        }
    }

    @Test
    fun `a name repeats only with a distintivo, and some repeat on purpose in a medium package`() {
        val small = generate(5)
        assertEquals(emptyList(), repeatedNames(small))
        val medium = generate(5, Profile.MEDIUM.counts)
        assertEquals(emptyList(), repeatedNames(medium))
        assertTrue(namesWithDistintivo(medium) > 0, "no name repeats in a medium package")
    }
}
