// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.features.portability.application.CheckCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.DamagedPackage
import io.github.ertyio.suiterol.features.portability.application.ExportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.ImportCampaignPackage
import io.github.ertyio.suiterol.features.portability.application.PackageOutput
import io.github.ertyio.suiterol.features.portability.application.PackageRejected
import io.github.ertyio.suiterol.features.portability.application.PackageTooLarge
import io.github.ertyio.suiterol.features.portability.domain.PackageIssue
import io.github.ertyio.suiterol.features.portability.domain.PackageReport
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.JsonSchema
import io.ktor.openapi.JsonType
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondOutputStream
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.post
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.URLEncoder
import kotlin.reflect.typeOf

/** The use cases of the export and import of a campaign (spec 013), bound by the composition root. */
class PortabilityUseCases(
    val exportCampaign: ExportCampaignPackage,
    val checkPackage: CheckCampaignPackage,
    val importPackage: ImportCampaignPackage,
)

/** A problem of a package: the [file] inside it, the [line] when there is one, and what is wrong (Spanish). */
@Serializable
data class PackageIssueDto(
    /** Path of the file in the package, such as `pnjs/Elira.md`. */
    val file: String,
    /** 1-based line of the file, absent when the problem is of the whole file. */
    val line: Int? = null,
    val message: String,
)

/** The result of checking a package. */
@Serializable
data class PackageReportDto(
    /** True when there are no errors. */
    val importable: Boolean,
    /** What stops the import; all of them are listed. */
    val errors: List<PackageIssueDto>,
    /** What the import would change or ignore. */
    val warnings: List<PackageIssueDto>,
)

/** The campaign an import created and the warnings of its package. */
@Serializable
data class ImportedCampaignDto(
    val campaign: CampaignDto,
    val warnings: List<PackageIssueDto>,
)

/** Problem `package-rejected` (400): the package cannot be imported. */
@Serializable
data class PackageRejectedProblem(
    val type: String,
    val title: String,
    val status: Int,
    val detail: String? = null,
    /** Every error of the package. */
    val errors: List<PackageIssueDto>,
)

/** The shape of the multipart body of the import routes: the package is sent as binary content. */
@Serializable
data class PackageUploadForm(
    /** The `.zip` package. */
    @JsonSchema.Format("binary")
    val file: String,
)

private fun PackageIssue.toDto() = PackageIssueDto(path, line, message)

private fun PackageReport.toDto() = PackageReportDto(importable, errors.map { it.toDto() }, warnings.map { it.toDto() })

private fun List<PackageIssue>.toJson(): JsonArray =
    JsonArray(
        map {
            JsonObject(
                mapOf(
                    "file" to JsonPrimitive(it.path),
                    "line" to (it.line?.let(::JsonPrimitive) ?: JsonNull),
                    "message" to JsonPrimitive(it.message),
                ),
            )
        },
    )

/** Maps the errors of a package to problems (spec 013 FR-017, FR-021); called by [installProblemDetails]. */
internal fun StatusPagesConfig.portabilityProblems() {
    exception<PackageTooLarge> { call, cause ->
        // The body was not read: the connection is closed after the answer instead of waiting for it.
        call.response.header(HttpHeaders.Connection, "close")
        call.respondProblem(ProblemSlug.PAYLOAD_TOO_LARGE, HttpStatusCode.PayloadTooLarge, cause.message)
    }
    exception<PackageRejected> { call, cause ->
        call.respondProblem(
            ProblemSlug.PACKAGE_REJECTED,
            HttpStatusCode.BadRequest,
            "El paquete no se puede importar",
            mapOf("errors" to cause.errors.toJson()),
        )
    }
    exception<DamagedPackage> { call, cause ->
        val error = PackageIssue("", null, cause.message)
        call.respondProblem(
            ProblemSlug.PACKAGE_REJECTED,
            HttpStatusCode.BadRequest,
            "El paquete no se puede importar",
            mapOf("errors" to listOf(error).toJson()),
        )
    }
}

/** The `filename` of the download: ASCII only, and no character that needs quoting. */
private fun asciiFallback(fileName: String): String =
    fileName.map { if (it.code in FIRST_PRINTABLE..LAST_PRINTABLE && it !in "\"\\/;%") it else '_' }.joinToString("")

private const val FIRST_PRINTABLE = 0x20
private const val LAST_PRINTABLE = 0x7E

private fun contentDisposition(fileName: String): String {
    val encoded = URLEncoder.encode(fileName, Charsets.UTF_8).replace("+", "%20")
    return "attachment; filename=\"${asciiFallback(fileName)}\"; filename*=UTF-8''$encoded"
}

/** Routes of the export and import of a campaign (spec 013); errors go to [installProblemDetails]. */
fun Route.portabilityRoutes(gateway: CampaignGateway) {
    exportRoute(gateway)
    importRoutes(gateway)
}

private fun Route.exportRoute(gateway: CampaignGateway) {
    /*
     * Export the whole campaign as a `.zip` package of Markdown files, images and the format documents.
     *
     * The answer is an attachment named after the campaign, built while the campaign is held and streamed after.
     *
     * Tag: Portability
     *
     * Responses:
     *  - 200 application/zip The package.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/export") {
        val id = call.campaignIdOrNotFound()
        val exported = gateway.portability.exportCampaign(id.value)
        // The temporary file is deleted when the last byte was written (the engine may finish after this handler).
        try {
            call.response.header(HttpHeaders.ContentDisposition, contentDisposition(exported.fileName))
            call.respondOutputStream(ContentType.Application.Zip) {
                val stream = this
                exported.use {
                    it.writeTo(PackageOutput { buffer, offset, length -> stream.write(buffer, offset, length) })
                }
            }
        } catch (
            @Suppress("TooGenericExceptionCaught") failure: Throwable,
        ) {
            exported.close()
            throw failure
        }
    }.describe {
        responses {
            HttpStatusCode.OK {
                description = "The package, as a download named after the campaign."
                ContentType.Application.Zip { schema = JsonSchema(type = JsonType.STRING, format = "binary") }
            }
        }
    }
}

private fun Route.importRoutes(gateway: CampaignGateway) {
    /*
     * Check a package without creating anything: every check of an import runs and the errors and warnings are listed.
     *
     * The package is the part `file` of a `multipart/form-data` body, at most 1 GiB; a declared `Content-Length` over
     * that is refused before the body is read.
     *
     * Tag: Portability
     *
     * Responses:
     *  - 200 application/json [PackageReportDto] The result; `importable` is false when there are errors.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: the body has no part `file`.
     *  - 413 application/problem+json [ProblemDetail] `payload-too-large`: the package is larger than 1 GiB.
     */
    post("/api/campaigns/import/check") {
        val report = call.withPackageFile { gateway.portability.checkPackage(it) }
        call.respond(report.toDto())
    }.describe {
        // The compiler extension does not read a multipart body, so it is described here (as the image upload).
        requestBody {
            description = "One part `file` with the `.zip` package; any other part is ignored."
            required = true
            ContentType.MultiPart.FormData {
                schema = buildSchema(typeOf<PackageUploadForm>())
            }
        }
    }

    /*
     * Import a package as a new campaign, or nothing: with any error no campaign is created and every error is listed.
     *
     * The package is the part `file` of a `multipart/form-data` body, at most 1 GiB. The campaign is named after the
     * package, with `(importada)`, `(importada 2)`... when that name is taken.
     *
     * Tag: Portability
     *
     * Responses:
     *  - 201 application/json [ImportedCampaignDto] The new campaign and the warnings of the package.
     *  - 400 application/problem+json [PackageRejectedProblem] `package-rejected`: the package has errors (`errors`).
     *  - 413 application/problem+json [ProblemDetail] `payload-too-large`: the package is larger than 1 GiB.
     */
    post("/api/campaigns/import") {
        val imported = call.withPackageFile { gateway.portability.importPackage(it) }
        val campaign = gateway.campaigns.get(CampaignId(imported.campaignId)).campaign
        call.respond(
            HttpStatusCode.Created,
            ImportedCampaignDto(campaign.toDto(), imported.warnings.map { it.toDto() }),
        )
    }.describe {
        // The compiler extension does not read a multipart body, so it is described here (as the image upload).
        requestBody {
            description = "One part `file` with the `.zip` package; any other part is ignored."
            required = true
            ContentType.MultiPart.FormData {
                schema = buildSchema(typeOf<PackageUploadForm>())
            }
        }
    }
}
