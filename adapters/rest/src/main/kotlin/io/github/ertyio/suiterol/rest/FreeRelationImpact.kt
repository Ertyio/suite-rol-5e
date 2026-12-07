// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import kotlin.uuid.Uuid

/**
 * The impact [dto] with the free relations the deletion takes with it (spec 009 FR-019): those that start or end at
 * any of [ids], the entities the deletion removes. The typed-link counts of each feature do not carry them.
 */
internal fun CampaignServices.withFreeRelations(
    dto: DeletionImpactDto,
    ids: Collection<Uuid>,
) = dto.copy(links = dto.links.copy(freeRelations = freeRelations.count(ids)))
