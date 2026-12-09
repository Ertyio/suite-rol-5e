// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.application

import io.github.ertyio.suiterol.core.campaign.domain.Campaign
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.campaign.domain.ImportedCampaignName
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import kotlin.time.Clock

/** A campaign with the number of NPCs and locations it contains (FR-008). */
data class CampaignDetails(
    val campaign: Campaign,
    val contents: Map<EntityType, Int>,
)

/** A requested change of a value: keep it or set it (a null value clears an optional field). */
sealed interface Change<out T> {
    data object Keep : Change<Nothing>

    data class Set<T>(
        val value: T,
    ) : Change<T>
}

/** FR-001, FR-002, FR-003. */
class CreateCampaign(
    private val catalog: CampaignCatalog,
    private val storage: CampaignStorage,
    private val clock: Clock,
) {
    /** Creates the campaign; throws `InvalidFields` or [CampaignNameTaken]. */
    operator fun invoke(
        name: String,
        description: String?,
    ): Campaign {
        val (cleanName, cleanDescription) =
            TextRules.validate {
                required("name", name, TextRules.NAME_MAX) to
                    optional("description", description, TextRules.CAMPAIGN_DESCRIPTION_MAX)
            }
        if (catalog.findByNameKey(NameKey.of(cleanName)) != null) throw CampaignNameTaken(cleanName)
        val now = clock.now()
        val campaign = Campaign(CampaignId.generate(), cleanName, cleanDescription, now, now)
        storage.create(campaign.id)
        var added = false
        try {
            catalog.add(campaign)
            added = true
        } finally {
            if (!added) storage.delete(campaign.id)
        }
        return campaign
    }
}

/** FR-004: most recently used first. */
class ListCampaigns(
    private val catalog: CampaignCatalog,
) {
    operator fun invoke(): List<Campaign> =
        catalog.list().sortedWith(
            compareByDescending<Campaign> { it.lastUsedAt }
                .thenByDescending { it.createdAt }
                .thenBy { it.id.toString() },
        )
}

/** FR-007, FR-008: a campaign with its content counts. */
class GetCampaign(
    private val catalog: CampaignCatalog,
    private val contents: CampaignContents,
) {
    operator fun invoke(id: CampaignId): CampaignDetails {
        val campaign = catalog.find(id) ?: throw CampaignNotFound(id)
        return CampaignDetails(campaign, contents.counts(id))
    }
}

/** FR-005, FR-006: opens the database and records the last use. */
class OpenCampaign(
    private val catalog: CampaignCatalog,
    private val storage: CampaignStorage,
    private val clock: Clock,
) {
    operator fun invoke(id: CampaignId): Campaign {
        val campaign = catalog.find(id) ?: throw CampaignNotFound(id)
        when (storage.open(id)) {
            StorageOpenResult.NewerVersion -> throw CampaignNewerVersion(id)
            StorageOpenResult.Opened -> Unit
        }
        val used = campaign.copy(lastUsedAt = clock.now())
        catalog.update(used)
        return used
    }
}

/** FR-002, FR-003, FR-007: renames or describes a campaign; last use is not touched. */
class UpdateCampaign(
    private val catalog: CampaignCatalog,
) {
    operator fun invoke(
        id: CampaignId,
        name: Change<String> = Change.Keep,
        description: Change<String?> = Change.Keep,
    ): Campaign {
        val campaign = catalog.find(id) ?: throw CampaignNotFound(id)
        val (newName, newDescription) =
            TextRules.validate {
                val checkedName =
                    when (name) {
                        Change.Keep -> campaign.name
                        is Change.Set -> required("name", name.value, TextRules.NAME_MAX)
                    }
                val checkedDescription =
                    when (description) {
                        Change.Keep -> campaign.description
                        is Change.Set -> optional("description", description.value, TextRules.CAMPAIGN_DESCRIPTION_MAX)
                    }
                checkedName to checkedDescription
            }
        val other = catalog.findByNameKey(NameKey.of(newName))
        if (other != null && other.id != id) throw CampaignNameTaken(newName)
        val updated = campaign.copy(name = newName, description = newDescription)
        catalog.update(updated)
        return updated
    }
}

/** FR-008: deletes the folder and the index row only when [confirmName] equals the name exactly. */
class DeleteCampaign(
    private val catalog: CampaignCatalog,
    private val storage: CampaignStorage,
) {
    operator fun invoke(
        id: CampaignId,
        confirmName: String?,
    ) {
        val campaign = catalog.find(id) ?: throw CampaignNotFound(id)
        if (confirmName != campaign.name) throw DeletionNotConfirmed(id)
        storage.delete(id)
        catalog.remove(id)
    }
}

/**
 * Spec 013 FR-014, FR-015: creates the folder and the database of a campaign made by an import, validated like
 * [CreateCampaign], without adding it to the list; the name is the given one or `<name> (importada)`... when taken.
 */
class PrepareImportedCampaign(
    private val catalog: CampaignCatalog,
    private val storage: CampaignStorage,
    private val clock: Clock,
) {
    /** Throws `InvalidFields` when the name or description break the limits of a campaign. */
    operator fun invoke(
        name: String,
        description: String?,
    ): Campaign {
        val (cleanName, cleanDescription) =
            TextRules.validate {
                required("name", name, TextRules.NAME_MAX) to
                    optional("description", description, TextRules.CAMPAIGN_DESCRIPTION_MAX)
            }
        val now = clock.now()
        val campaign =
            Campaign(
                CampaignId.generate(),
                ImportedCampaignName.of(cleanName) { catalog.findByNameKey(it) != null },
                cleanDescription,
                now,
                now,
            )
        storage.create(campaign.id)
        return campaign
    }
}

/**
 * Adds a prepared campaign to the list. When another campaign took its name meanwhile the name is chosen again; the
 * campaign that was added is returned.
 */
class PublishImportedCampaign(
    private val catalog: CampaignCatalog,
) {
    operator fun invoke(campaign: Campaign): Campaign {
        val published =
            campaign.copy(
                name = ImportedCampaignName.of(campaign.name) { catalog.findByNameKey(it) != null },
            )
        catalog.add(published)
        return published
    }
}

/** Deletes the folder of a prepared campaign that was never published (a failed import). */
class DiscardImportedCampaign(
    private val storage: CampaignStorage,
) {
    operator fun invoke(id: CampaignId) = storage.delete(id)
}
