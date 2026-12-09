// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.application

import io.github.ertyio.suiterol.features.portability.domain.PackageIssue

/** The package is larger than the limit (spec 013 FR-021). */
class PackageTooLarge(
    val limit: Long,
) : RuntimeException("El fichero supera el límite de 1 GB")

/** The file is not a readable archive, or is too big once unpacked (spec 013 NFR-003). */
class DamagedPackage(
    override val message: String,
) : RuntimeException(message)

/** An entry of the archive is larger than allowed. */
class EntryTooLarge(
    val path: String,
    val limit: Long,
) : RuntimeException("«$path» supera el límite de $limit bytes")

/** The package cannot be imported: [errors] lists every reason (spec 013 FR-017). */
class PackageRejected(
    val errors: List<PackageIssue>,
) : RuntimeException("El paquete no se puede importar: ${errors.size} errores")
