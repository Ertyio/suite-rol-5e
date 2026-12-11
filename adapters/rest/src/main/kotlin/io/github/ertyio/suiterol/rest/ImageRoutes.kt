// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.images.application.GalleryImage
import io.github.ertyio.suiterol.features.images.application.ImageNotFound
import io.github.ertyio.suiterol.features.images.application.ImageTooLarge
import io.github.ertyio.suiterol.features.images.application.UnsupportedImageFormat
import io.github.ertyio.suiterol.features.images.domain.Image
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.JsonSchema
import io.ktor.openapi.JsonType
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable
import kotlin.reflect.typeOf
import kotlin.uuid.Uuid

/** An NPC or a PC that has an image as its portrait. */
@Serializable
data class ImageUserDto(
    val id: String,
    /** `NPC` or `PC`. */
    val type: EntityType,
    val name: String,
    val disambiguator: String? = null,
)

/** An image of the campaign; its bytes are read from `GET /images/{imageId}/content`. */
@Serializable
data class ImageDto(
    val id: String,
    val name: String,
    /** `PNG`, `JPEG` or `WEBP`. */
    val format: String,
    val sizeBytes: Long,
    /** ISO-8601 instant. */
    val uploadedAt: String,
    /** The NPCs and PCs whose portrait it is, ordered by name ignoring case and accents. */
    val usedBy: List<ImageUserDto>,
)

/** The answer of an upload: the image and whether the same content was already in the campaign. */
@Serializable
data class UploadedImageDto(
    val image: ImageDto,
    /** True when the file was already in the campaign; the image is then the existing one, its name unchanged. */
    val existing: Boolean,
)

/** Body of `PATCH /api/campaigns/{campaignId}/images/{imageId}`. */
@Serializable
data class RenameImageRequest(
    /** Required, 1 to 120 characters after trimming. */
    val name: String = "",
)

/** The shape of the multipart body of `POST /images`: the file is sent as binary content. */
@Serializable
data class UploadImageForm(
    /** The image file. */
    @JsonSchema.Format("binary")
    val file: String,
)

/** Body of `PUT /npcs/{npcId}/portrait` and `PUT /player-characters/{pcId}/portrait`. */
@Serializable
data class PortraitRequest(
    /** Required: the id of an image of the campaign. */
    val imageId: String? = null,
)

internal fun GalleryImage.toDto() =
    ImageDto(
        image.id.toString(),
        image.name,
        image.format.name,
        image.sizeBytes,
        image.uploadedAt.toString(),
        usedBy.map { ImageUserDto(it.ref.id.toString(), it.ref.type, it.name, it.disambiguator) },
    )

/** The `{imageId}` path parameter as an id; a malformed one throws [MalformedPathId] (404 `not-found`). */
internal fun ApplicationCall.imageIdOrNotFound(): Uuid =
    parameters["imageId"]?.let { runCatching { Uuid.parse(it) }.getOrNull() }
        ?: throw MalformedPathId("imageId")

/** Maps the errors of the images to problems (FR-002, FR-015); called by [installProblemDetails]. */
internal fun StatusPagesConfig.imageProblems() {
    exception<ImageNotFound> { call, _ ->
        call.respondProblem(ProblemSlug.NOT_FOUND, HttpStatusCode.NotFound)
    }
    exception<UnsupportedImageFormat> { call, _ ->
        call.respondProblem(ProblemSlug.UNSUPPORTED_MEDIA_TYPE, HttpStatusCode.UnsupportedMediaType)
    }
    exception<ImageTooLarge> { call, _ ->
        call.respondProblem(ProblemSlug.PAYLOAD_TOO_LARGE, HttpStatusCode.PayloadTooLarge)
    }
}

private const val CACHE_CONTROL_IMAGE = "private, max-age=31536000, immutable"

/** The strong entity tag of an image: its content digest, which never changes for an id. */
private fun Image.etag(): String = "\"$contentHash\""

/** Whether an `If-None-Match` header names [etag] (or `*`), ignoring weak markers. */
private fun ifNoneMatches(
    header: String?,
    etag: String,
): Boolean =
    header
        ?.split(',')
        ?.map { it.trim().removePrefix("W/") }
        ?.any { it == etag || it == "*" } == true

/** Routes of the images of a campaign (spec 012 FR-001 to FR-013); errors are mapped by [installProblemDetails]. */
fun Route.imageRoutes(gateway: CampaignGateway) {
    imageUploadRoute(gateway)
    imageReadRoutes(gateway)
    imageWriteRoutes(gateway)
}

private fun Route.imageUploadRoute(gateway: CampaignGateway) {
    /*
     * Upload a PNG, JPEG or WebP image (at most 10 MiB) as the part `file` of a `multipart/form-data` body.
     *
     * The format is told by the content and not by the file name, which only gives the image its name (without the
     * extension; `Imagen` when nothing is left). A file with the same content as an image of the campaign is not
     * stored again: the existing image is answered with its name unchanged.
     *
     * Tag: Images
     *
     * Responses:
     *  - 201 application/json [UploadedImageDto] The new image.
     *  - 200 application/json [UploadedImageDto] The same content was already in the campaign: the existing image.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the body has no part `file`.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 413 application/problem+json [ProblemDetail] `payload-too-large`: the file is larger than 10 MiB.
     *  - 415 application/problem+json [ProblemDetail] `unsupported-media-type`: it is not a PNG, JPEG or WebP image.
     */
    post("/api/campaigns/{campaignId}/images") {
        val id = call.campaignIdOrNotFound()
        val file = call.receiveImageFile()
        val (answer, existing) =
            gateway.inCampaign(id) {
                val uploaded = it.images.upload(file.fileName, file.bytes)
                it.images.list.of(uploaded.image) to uploaded.existing
            }
        call.respond(
            if (existing) HttpStatusCode.OK else HttpStatusCode.Created,
            UploadedImageDto(answer.toDto(), existing),
        )
    }.describe {
        // The compiler extension does not read a multipart body, so it is described here (plan 012 section 5).
        requestBody {
            description = "One part `file` with the image; any other part is ignored."
            required = true
            ContentType.MultiPart.FormData {
                schema = buildSchema(typeOf<UploadImageForm>())
            }
        }
    }
}

private fun Route.imageReadRoutes(gateway: CampaignGateway) {
    /*
     * The images of the campaign, the most recently uploaded first, each with the NPCs and PCs that use it as a
     * portrait.
     *
     * Tag: Images
     *
     * Responses:
     *  - 200 application/json The images.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/images") {
        val id = call.campaignIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.images.list() }.map { it.toDto() })
    }

    /*
     * The bytes of an image, with its own media type (`image/png`, `image/jpeg` or `image/webp`).
     *
     * Served with `X-Content-Type-Options: nosniff` and a year of private caching, since an id never changes its
     * bytes. The `ETag` is the content digest; an `If-None-Match` with it answers `304`.
     *
     * Tag: Images
     *
     * Responses:
     *  - 200 image/png The image (its own media type: `image/png`, `image/jpeg` or `image/webp`).
     *  - 304 The image has not changed.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or image, or another campaign's.
     */
    get("/api/campaigns/{campaignId}/images/{imageId}/content") {
        val id = call.campaignIdOrNotFound()
        val imageId = call.imageIdOrNotFound()
        val ifNoneMatch = call.request.headers[HttpHeaders.IfNoneMatch]
        val (image, bytes) =
            gateway.inCampaign(id) {
                val image = it.images.content.metadata(imageId)
                if (ifNoneMatches(ifNoneMatch, image.etag())) image to null else it.images.content(imageId)
            }
        call.response.header(HttpHeaders.ETag, image.etag())
        call.response.header(HttpHeaders.CacheControl, CACHE_CONTROL_IMAGE)
        call.response.header("X-Content-Type-Options", "nosniff")
        if (bytes == null) {
            call.respond(HttpStatusCode.NotModified)
        } else {
            call.respondBytes(bytes, ContentType.parse(image.format.mediaType))
        }
    }.describe {
        // The compiler extension names one media type; the bytes come in the media type of the stored format.
        responses {
            HttpStatusCode.OK {
                description = "The image, in the media type of its format."
                val binary = JsonSchema(type = JsonType.STRING, format = "binary")
                listOf(ContentType.Image.PNG, ContentType.Image.JPEG, ContentType("image", "webp")).forEach {
                    it { schema = binary }
                }
            }
        }
    }
}

private fun Route.imageWriteRoutes(gateway: CampaignGateway) {
    /*
     * Rename an image. The name is trimmed and has 1 to 120 characters; names may repeat.
     *
     * Tag: Images
     *
     * Responses:
     *  - 200 application/json [ImageDto] The renamed image.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the name is empty or too long.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or image.
     */
    patch("/api/campaigns/{campaignId}/images/{imageId}") {
        val id = call.campaignIdOrNotFound()
        val imageId = call.imageIdOrNotFound()
        val body = call.receiveEntityBody<RenameImageRequest>()
        val renamed =
            gateway.inCampaign(id) {
                it.images.list.of(it.images.rename(imageId, body.name))
            }
        call.respond(renamed.toDto())
    }

    /*
     * Delete an image: in one transaction it stops being the portrait of every NPC and PC that used it and its row
     * goes; its file is deleted after.
     *
     * Tag: Images
     *
     * Responses:
     *  - 204 The image is deleted.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or image.
     */
    delete("/api/campaigns/{campaignId}/images/{imageId}") {
        val id = call.campaignIdOrNotFound()
        val imageId = call.imageIdOrNotFound()
        gateway.inCampaign(id) { it.images.delete(imageId) }
        call.respond(HttpStatusCode.NoContent)
    }
}
