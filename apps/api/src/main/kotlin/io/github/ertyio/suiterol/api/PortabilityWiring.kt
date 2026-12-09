// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.application.DiscardImportedCampaign
import io.github.ertyio.suiterol.core.campaign.application.PrepareImportedCampaign
import io.github.ertyio.suiterol.core.campaign.application.PublishImportedCampaign
import io.github.ertyio.suiterol.core.campaign.domain.Campaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassPorting
import io.github.ertyio.suiterol.features.images.application.ExportedImages
import io.github.ertyio.suiterol.features.images.application.ImageFiles
import io.github.ertyio.suiterol.features.images.application.ImportImage
import io.github.ertyio.suiterol.features.images.domain.ImageFormat
import io.github.ertyio.suiterol.features.images.domain.MAX_IMAGE_BYTES
import io.github.ertyio.suiterol.features.information.application.InfoItemPorting
import io.github.ertyio.suiterol.features.information.application.PlainText
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgeDirectory
import io.github.ertyio.suiterol.features.knowledge.application.KnowledgePorting
import io.github.ertyio.suiterol.features.links.application.LinksPorting
import io.github.ertyio.suiterol.features.locations.application.LocationPorting
import io.github.ertyio.suiterol.features.npcs.application.NpcPorting
import io.github.ertyio.suiterol.features.organizations.application.OrganizationPorting
import io.github.ertyio.suiterol.features.playercharacters.application.PcPorting
import io.github.ertyio.suiterol.features.portability.application.CampaignIndex
import io.github.ertyio.suiterol.features.portability.application.CampaignInfo
import io.github.ertyio.suiterol.features.portability.application.ImageCheck
import io.github.ertyio.suiterol.features.portability.application.MentionLinks
import io.github.ertyio.suiterol.features.portability.application.NewCampaign
import io.github.ertyio.suiterol.features.portability.application.NewCampaigns
import io.github.ertyio.suiterol.features.portability.application.PackageImages
import io.github.ertyio.suiterol.features.portability.application.PortingContext
import io.github.ertyio.suiterol.features.portability.domain.PackageImage
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** The context of one campaign, or of none (spec 013 plan 2.7): contributors, images and the rebuilds of an import. */
internal class CampaignPortingContext(
    override val campaign: CampaignInfo?,
    override val contributors: List<PortableContributor>,
    override val images: PackageImages,
    override val transactions: TransactionRunner,
    override val mentions: MentionLinks,
    override val index: CampaignIndex,
) : PortingContext

/** The images of a package over the images of the open campaign; [exported] and [import] are null without one. */
internal class PackageImagesOver(
    private val exported: ExportedImages?,
    private val import: ImportImage?,
    private val files: ImageFiles,
) : PackageImages {
    override fun all(): List<PackageImage> =
        checkNotNull(exported) { NO_CAMPAIGN }().map {
            PackageImage(it.id, it.name, it.format.extension, it.uploadedAt)
        }

    override fun bytes(id: Uuid): ByteArray {
        val source = checkNotNull(exported) { NO_CAMPAIGN }
        val image = source().first { it.id == id }
        return source.bytes(image)
    }

    override fun check(bytes: ByteArray): ImageCheck =
        when {
            bytes.size > MAX_IMAGE_BYTES -> {
                ImageCheck.Invalid("la imagen supera el límite de 10 MB")
            }

            else -> {
                ImageFormat.detect(bytes)?.let { ImageCheck.Valid(it.extension) }
                    ?: ImageCheck.Invalid("no es una imagen PNG, JPEG ni WebP")
            }
        }

    override fun digest(bytes: ByteArray): String = files.digest(bytes)

    override fun import(
        id: Uuid,
        name: String,
        uploadedAt: Instant,
        bytes: ByteArray,
    ) {
        checkNotNull(import) { NO_CAMPAIGN }(id, name, uploadedAt, bytes)
    }

    private companion object {
        const val NO_CAMPAIGN = "there is no campaign in a detached context"
    }
}

/**
 * Contributors that read keys and sections and check parts but have no database (the detached context of a check):
 * their repositories fail when used. Same order as the real ones.
 */
internal fun detachedContributors(plainText: PlainText) =
    listOf<PortableContributor>(
        CharacterClassPorting(unavailable()),
        LocationPorting(unavailable()),
        OrganizationPorting(unavailable()),
        NpcPorting(unavailable()),
        PcPorting(unavailable()),
        InfoItemPorting(unavailable(), plainText),
        LinksPorting(unavailable(), unavailable()),
        KnowledgePorting(unavailable(), KnowledgeDirectory { null }),
    )

private inline fun <reified T : Any> unavailable(): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        error("${method.name} needs a campaign")
    } as T

/** A transaction runner for a context that has no database. */
internal object NoTransactions : TransactionRunner {
    override fun <T> inTransaction(block: () -> T): T = error("a detached context has no transactions")
}

/** `NewCampaigns` over the use cases of `core/campaign`; keeps the prepared campaigns until they are published. */
internal class CampaignsForImport(
    private val prepare: PrepareImportedCampaign,
    private val publish: PublishImportedCampaign,
    private val discard: DiscardImportedCampaign,
) : NewCampaigns {
    private val prepared = ConcurrentHashMap<Uuid, Campaign>()

    /** The prepared, not yet published campaign [id], if any. */
    fun preparedCampaign(id: Uuid): Campaign? = prepared[id]

    override fun prepare(
        name: String,
        description: String?,
    ): NewCampaign {
        val campaign = prepare.invoke(name, description)
        prepared[campaign.id.value] = campaign
        return NewCampaign(campaign.id.value, campaign.name)
    }

    override fun publish(campaign: NewCampaign): NewCampaign {
        val ready = checkNotNull(prepared[campaign.id]) { "campaign ${campaign.id} was not prepared" }
        val published = publish.invoke(ready)
        prepared.remove(campaign.id)
        return NewCampaign(published.id.value, published.name)
    }

    override fun discard(campaign: NewCampaign) {
        prepared.remove(campaign.id)
        discard.invoke(CampaignId(campaign.id))
    }
}

/** Empties the temporary folder of packages (spec 013 plan 2.7): nothing in it survives a restart. */
internal fun emptiedFolder(folder: Path): Path {
    if (folder.exists() && folder.isDirectory()) {
        Files.walk(folder).use { paths ->
            paths.sorted(Comparator.reverseOrder()).filter { it != folder }.forEach { Files.deleteIfExists(it) }
        }
    }
    return Files.createDirectories(folder)
}
