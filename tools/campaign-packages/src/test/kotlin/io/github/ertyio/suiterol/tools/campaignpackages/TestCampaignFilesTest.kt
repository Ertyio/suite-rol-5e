// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertTrue

/**
 * The files of the test campaign "La Costa Rota" (spec 018 FR-001 to FR-005, plan §8): `tools/campaign-packages/
 * la-costa-rota/`, read as they are. Each test lists every offending file. The content is written in T04, so the whole
 * class is disabled until then.
 */
@Disabled("T04")
class TestCampaignFilesTest {
    private val content: PackageContent by lazy {
        val root =
            File(checkNotNull(System.getProperty("suiterol.testCampaignDir")) { "suiterol.testCampaignDir is not set" })
        assertTrue(root.isDirectory, "the folder of the campaign does not exist: $root")
        PackageContent(
            root
                .walkTopDown()
                .filter { it.isFile }
                .associate { it.relativeTo(root).path.replace(File.separatorChar, '/') to it.readText() }
                .toSortedMap(),
        )
    }

    private fun assertNoProblems(problems: List<String>) =
        assertTrue(
            problems.isEmpty(),
            "\n" + problems.joinToString("\n"),
        )

    @Test
    fun `the campaign is called La Costa Rota, in format 2, and the entities are 425 in the eight folders`() {
        assertNoProblems(
            FileChecks.structureAndCounts(
                content,
                mapOf(
                    PackageFolder.PNJS to 100,
                    PackageFolder.UBICACIONES to 60,
                    PackageFolder.ORGANIZACIONES to 20,
                    PackageFolder.INFORMACION to 100,
                    PackageFolder.CONCEPTOS to 45,
                    PackageFolder.OBJETOS to 55,
                    PackageFolder.CLASES to 40,
                    PackageFolder.PJS to 5,
                ),
            ),
        )
        val header = content.campaignHeader
        assertTrue(header?.value("nombre").scalar() == "La Costa Rota", "$CAMPAIGN_FILE: nombre is not 'La Costa Rota'")
        assertTrue(header?.value("formato").scalar() == "2", "$CAMPAIGN_FILE: formato is not 2")
    }

    @Test
    fun `no file has an id, a UUID or a date other than copiado`() = assertNoProblems(FileChecks.noIds(content))

    @Test
    fun `every reference and every mention link points to a file of the package`() =
        assertNoProblems(FileChecks.unresolvedLinks(content))

    @Test
    fun `no entity is isolated`() = assertNoProblems(FileChecks.isolatedEntities(content))

    @Test
    fun `names are in NFC and no two files of a folder differ only in case`() =
        assertNoProblems(FileChecks.namesAndFiles(content))

    @Test
    fun `file names follow the format of the package`() = assertNoProblems(FileChecks.fileNames(content))

    @Test
    fun `the locations are 4 regions, 6 towns, 6 adjacent places, 22 places inside towns and 22 sites`() =
        assertNoProblems(FileChecks.locations(content))

    @Test
    fun `roles mix common roles, roles used once and the six gods`() = assertNoProblems(FileChecks.roles(content))
}
