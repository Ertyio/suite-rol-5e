// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.alpha.application

import io.github.ertyio.suiterol.features.alpha.domain.AlphaId
import io.github.ertyio.suiterol.core.campaign.CampaignId
import kotlin.uuid.Uuid
import kotlinx.serialization.Serializable

@Serializable
class Alpha(val id: AlphaId, val campaign: CampaignId, val uuid: Uuid)
