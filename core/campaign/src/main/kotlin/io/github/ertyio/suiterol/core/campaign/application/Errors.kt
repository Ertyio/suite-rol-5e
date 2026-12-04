// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.core.campaign.application

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId

/** Business errors of the campaign use cases. */
sealed class CampaignError(
    message: String,
) : RuntimeException(message)

/** No campaign has this id. */
class CampaignNotFound(
    val id: CampaignId,
) : CampaignError("Campaign $id not found")

/** Another campaign already has this name (same-name rule). */
class CampaignNameTaken(
    val name: String,
) : CampaignError("A campaign named '$name' already exists")

/** The campaign database was created by a newer version of the app. */
class CampaignNewerVersion(
    val id: CampaignId,
) : CampaignError("Campaign $id was created with a newer version of the app")

/** The typed confirmation does not equal the campaign name exactly. */
class DeletionNotConfirmed(
    val id: CampaignId,
) : CampaignError("Deletion of campaign $id was not confirmed")
