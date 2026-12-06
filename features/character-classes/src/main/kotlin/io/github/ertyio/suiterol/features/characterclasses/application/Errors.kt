// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.characterclasses.application

import io.github.ertyio.suiterol.features.characterclasses.domain.CharacterClassRef
import kotlin.uuid.Uuid

sealed class CharacterClassError(
    message: String,
) : RuntimeException(message)

/** The class does not exist in the campaign. */
class CharacterClassNotFound(
    val id: Uuid,
) : CharacterClassError("Character class $id not found")

/** Another class already has the same name; [matches] lists it (FR-001). */
class DuplicateCharacterClassName(
    val matches: List<CharacterClassRef>,
) : CharacterClassError("A class or trade with the same name already exists")
