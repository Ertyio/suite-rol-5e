// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.information.application

import kotlin.uuid.Uuid

sealed class InformationError(
    message: String,
) : RuntimeException(message)

/** The information item does not exist in the campaign. */
class InfoItemNotFound(
    val id: Uuid,
) : InformationError("Information item $id not found")
