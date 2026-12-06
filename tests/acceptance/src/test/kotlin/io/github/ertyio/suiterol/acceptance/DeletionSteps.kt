// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import io.cucumber.java.es.Cuando

/**
 * Steps of `deletion.feature` (contracts: plan 007 §2.6, "Impact" and "Delete"). The impact answer is read with the
 * generic response steps (`links.memberships`, `mentionedIn`, `contained`...). A deleted entity stays remembered, so
 * the scenarios can ask for it afterwards and see a 404.
 */
class DeletionSteps {
    @Cuando("elimino el elemento de tipo {string} {string}")
    fun delete(
        type: String,
        key: String,
    ) = world().delete(entityPath(type, key))

    @Cuando("elimino la ubicación {string} subiendo las contenidas un nivel")
    fun deleteMovingUp(key: String) = world().delete(entityPath("ubicación", key) + "?contained=moveUp")

    @Cuando("elimino la ubicación {string} y también las contenidas")
    fun deleteWithContained(key: String) = world().delete(entityPath("ubicación", key) + "?contained=delete")

    @Cuando("elimino la ubicación {string} sin indicar qué hacer con las contenidas")
    fun deleteWithoutChoice(key: String) = world().delete(entityPath("ubicación", key))

    @Cuando("elimino un elemento desconocido de tipo {string}")
    fun deleteUnknown(type: String) = world().delete(world().campaignPath(typePath(type), randomId()))

    @Cuando("consulto el impacto de eliminar el elemento de tipo {string} {string}")
    fun impact(
        type: String,
        key: String,
    ) = world().get(entityPath(type, key) + "/deletion-impact")

    @Cuando("consulto el impacto de eliminar la ubicación {string} subiendo las contenidas un nivel")
    fun impactMovingUp(key: String) = world().get(entityPath("ubicación", key) + "/deletion-impact?contained=moveUp")

    @Cuando("consulto el impacto de eliminar la ubicación {string} y también las contenidas")
    fun impactWithContained(key: String) =
        world().get(entityPath("ubicación", key) + "/deletion-impact?contained=delete")

    @Cuando("consulto el impacto de eliminar un elemento desconocido de tipo {string}")
    fun impactUnknown(type: String) = world().get(world().campaignPath(typePath(type), randomId(), "deletion-impact"))

    private fun entityPath(
        type: String,
        key: String,
    ) = world().campaignPath(typePath(type), world().entityId(typeKey(type), key))
}
