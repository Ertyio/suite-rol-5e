// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.images.application

import kotlin.uuid.Uuid

sealed class ImageError(
    message: String,
) : RuntimeException(message)

/** The image does not exist in the campaign (FR-015). */
class ImageNotFound(
    val id: Uuid,
) : ImageError("Image $id not found")

/** FR-002: the file is larger than 10 MiB. */
class ImageTooLarge : ImageError("The image is larger than the limit")

/** FR-002: the content is not a PNG, JPEG or WebP image. */
class UnsupportedImageFormat : ImageError("The file is not a PNG, JPEG or WebP image")
