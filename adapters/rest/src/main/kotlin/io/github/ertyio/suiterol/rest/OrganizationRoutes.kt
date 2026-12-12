// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.rest

import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import kotlinx.serialization.json.JsonObject

/** Routes of the organizations of a campaign (FR-012, FR-017); errors are mapped by [installProblemDetails]. */
fun Route.organizationRoutes(gateway: CampaignGateway) {
    /*
     * The organizations of the campaign, ordered alphabetically ignoring case and accents.
     *
     * Tag: Organizations
     *
     * Parameters:
     *  - value [query] A type to keep; repeat it for several: the entities that have any of them, ignoring case
     *    and accents. Absent keeps every one.
     *
     * Responses:
     *  - 200 application/json The organizations as id, name and disambiguator.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/organizations") {
        val id = call.campaignIdOrNotFound()
        val values = call.valueParameters()
        call.respond(
            gateway.inCampaign(id) {
                it.organizations
                    .list()
                    .classifiedBy(it.listFilters.organizations, values) { organization -> organization.id }
                    .map { organization -> organization.toDto() }
            },
        )
    }

    /*
     * Create an organization; only the name is required. A name equal (ignoring case, accents and extra spaces) to
     * another organization's is refused unless a disambiguator that is not yet used with that name is given.
     *
     * Tag: Organizations
     *
     * Responses:
     *  - 201 application/json [OrganizationDto] The created organization.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    post("/api/campaigns/{campaignId}/organizations") {
        val id = call.campaignIdOrNotFound()
        val body = call.receiveEntityBody<CreateOrganizationRequest>()
        val new =
            NewOrganization(body.name, body.disambiguator, body.description, body.types.orEmpty(), body.secret)
        call.respond(HttpStatusCode.Created, gateway.inCampaign(id) { it.organizations.create(new) }.toDto())
    }

    /*
     * Get an organization with its whole sheet.
     *
     * Tag: Organizations
     *
     * Responses:
     *  - 200 application/json [OrganizationDto] The organization.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or organization.
     */
    get("/api/campaigns/{campaignId}/organizations/{organizationId}") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        call.respond(gateway.inCampaign(id) { it.organizations.get(organizationId) }.toDto())
    }

    /*
     * Change an organization. The body is a JSON object with optional `name`, `disambiguator`, `description`,
     * `types` and `secret`: an absent member is unchanged and `null` clears it.
     *
     * Tag: Organizations
     *
     * Responses:
     *  - 200 application/json [OrganizationDto] The updated organization.
     *  - 400 application/problem+json [ValidationProblem] `validation-failed`: a field is invalid.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign or organization.
     *  - 409 application/problem+json [DuplicateNameProblem] `duplicate-name`: the name is already used.
     */
    patch("/api/campaigns/{campaignId}/organizations/{organizationId}") {
        val id = call.campaignIdOrNotFound()
        val organizationId = call.organizationIdOrNotFound()
        val changes = call.receiveEntityBody<JsonObject>().toOrganizationChanges()
        call.respond(gateway.inCampaign(id) { it.organizations.update(organizationId, changes) }.toDto())
    }

    /*
     * Organization types already used in the campaign that start with `prefix` (ignoring case and accents),
     * sorted, at most 20.
     *
     * Tag: Organizations
     *
     * Parameters:
     *  - prefix [query] The typed text; empty or absent suggests the first types.
     *
     * Responses:
     *  - 200 application/json The types.
     *  - 404 application/problem+json [ProblemDetail] `not-found`: unknown campaign.
     */
    get("/api/campaigns/{campaignId}/organization-types") {
        val id = call.campaignIdOrNotFound()
        val prefix = call.request.queryParameters["prefix"].orEmpty()
        call.respond(gateway.inCampaign(id) { it.organizations.typeSuggestions(prefix) })
    }
}
