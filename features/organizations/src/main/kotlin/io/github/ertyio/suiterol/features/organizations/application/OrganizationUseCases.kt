// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.organizations.application

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.NameKey
import io.github.ertyio.suiterol.core.campaign.domain.TextRules
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.organizations.domain.MAX_SUGGESTIONS
import io.github.ertyio.suiterol.features.organizations.domain.Organization
import io.github.ertyio.suiterol.features.organizations.domain.OrganizationRef
import io.github.ertyio.suiterol.features.organizations.domain.organizationOrder
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** The bundle of use cases the REST layer receives. */
@Suppress("LongParameterList")
class OrganizationUseCases(
    val create: CreateOrganization,
    val get: GetOrganization,
    val list: ListOrganizations,
    val update: UpdateOrganization,
    val typeSuggestions: SuggestOrganizationTypes,
    val rewriteText: RewriteOrganizationText,
    val delete: DeleteOrganization,
    val deletionImpact: OrganizationDeletionImpact,
)

/** Values of a new organization; text values are validated and trimmed by [CreateOrganization]. */
data class NewOrganization(
    val name: String,
    val disambiguator: String? = null,
    val description: String? = null,
    val types: List<String> = emptyList(),
    val secret: String? = null,
)

/** Requested changes of an organization; a [Change.Keep] field is left as it is. */
data class OrganizationChanges(
    val name: Change<String> = Change.Keep,
    val disambiguator: Change<String?> = Change.Keep,
    val description: Change<String?> = Change.Keep,
    val types: Change<List<String>> = Change.Keep,
    val secret: Change<String?> = Change.Keep,
)

private fun OrganizationRepository.requireOrg(id: Uuid): Organization = find(id) ?: throw OrganizationNotFound(id)

private fun OrganizationRepository.sameNameAs(
    name: String,
    disambiguator: String?,
    except: Uuid?,
): List<OrganizationRef> {
    val disambiguatorKey = disambiguator?.let { NameKey.of(it) }
    return findByNameKey(NameKey.of(name))
        .filter { it.id != except }
        .filter { disambiguatorKey == null || it.disambiguator?.let(NameKey::of) == disambiguatorKey }
        .map { it.toRef() }
        .sortedWith(organizationOrder)
}

private class Validated(
    val name: String,
    val disambiguator: String?,
    val description: String?,
    val types: List<String>,
    val secret: String?,
)

private fun validate(
    name: String,
    disambiguator: String?,
    description: String?,
    types: List<String>,
    secret: String?,
): Validated =
    TextRules.validate {
        Validated(
            required("name", name, TextRules.NAME_MAX),
            optional("disambiguator", disambiguator, TextRules.DISAMBIGUATOR_MAX),
            optional("description", description, TextRules.LONG_TEXT_MAX),
            tags("types", types, TextRules.TAG_MAX),
            optional("secret", secret, TextRules.LONG_TEXT_MAX),
        )
    }

/** FR-012, FR-017, FR-023: creates an organization from a name alone or a fuller sheet. */
class CreateOrganization(
    private val repository: OrganizationRepository,
    private val indexer: OrganizationSearchIndexer,
    private val knowledge: OrganizationCommonKnowledge,
    private val mentions: TextMentions,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields` or [DuplicateOrganizationName]; nothing is saved then. The description and the secret
     * are stored canonical.
     */
    operator fun invoke(new: NewOrganization): Organization {
        val valid = validate(new.name, new.disambiguator, new.description, new.types, new.secret)
        return transactions.inTransaction {
            val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = null)
            if (matches.isNotEmpty()) throw DuplicateOrganizationName(matches)
            val now = clock.now()
            val id = Uuid.generateV7()
            val organization =
                Organization(
                    id,
                    valid.name,
                    valid.disambiguator,
                    mentions.sync(id, MentionField.DESCRIPTION, valid.description),
                    valid.types,
                    mentions.sync(id, MentionField.SECRET, valid.secret),
                    now,
                    now,
                )
            repository.insert(organization)
            indexer.index(searchDocumentOf(organization, knowledge))
            organization
        }
    }
}

/** An organization with all its values. */
class GetOrganization(
    private val repository: OrganizationRepository,
) {
    /** Throws [OrganizationNotFound]. */
    operator fun invoke(id: Uuid): Organization = repository.requireOrg(id)
}

/** FR-012: every organization, ordered alphabetically ignoring case and accents. */
class ListOrganizations(
    private val repository: OrganizationRepository,
) {
    operator fun invoke(): List<OrganizationRef> = repository.all().map { it.toRef() }.sortedWith(organizationOrder)
}

/** FR-012, FR-017, FR-023: changes values, types or secret part of an organization. */
@Suppress("LongParameterList")
class UpdateOrganization(
    private val repository: OrganizationRepository,
    private val indexer: OrganizationSearchIndexer,
    private val knowledge: OrganizationCommonKnowledge,
    private val organizationRenamed: OrganizationRenamed,
    private val mentions: TextMentions,
    private val entityRenamed: EntityRenamed,
    private val transactions: TransactionRunner,
    private val clock: Clock,
) {
    /**
     * Throws `InvalidFields`, [OrganizationNotFound] or [DuplicateOrganizationName]; nothing changes then. A
     * description or secret that is set is stored canonical and its mentions are synchronised; a rename reaches the
     * texts that mention the organization.
     */
    operator fun invoke(
        id: Uuid,
        changes: OrganizationChanges,
    ): Organization =
        transactions.inTransaction {
            val current = repository.requireOrg(id)
            val valid =
                validate(
                    (changes.name as? Change.Set)?.value ?: current.name,
                    if (changes.disambiguator is Change.Set) changes.disambiguator.value else current.disambiguator,
                    if (changes.description is Change.Set) changes.description.value else current.description,
                    (changes.types as? Change.Set)?.value ?: current.types,
                    if (changes.secret is Change.Set) changes.secret.value else current.secret,
                )
            if (renamed(current, valid)) {
                val matches = repository.sameNameAs(valid.name, valid.disambiguator, except = id)
                if (matches.isNotEmpty()) throw DuplicateOrganizationName(matches)
            }
            val updated =
                current.copy(
                    name = valid.name,
                    disambiguator = valid.disambiguator,
                    description = canonical(id, MentionField.DESCRIPTION, changes.description, valid.description),
                    types = valid.types,
                    secret = canonical(id, MentionField.SECRET, changes.secret, valid.secret),
                    updatedAt = clock.now(),
                )
            repository.update(updated)
            indexer.index(searchDocumentOf(updated, knowledge))
            if (current.name != updated.name || current.disambiguator != updated.disambiguator) {
                organizationRenamed.renamed(id)
                entityRenamed.renamed(id)
            }
            updated
        }

    private fun canonical(
        id: Uuid,
        field: MentionField,
        change: Change<String?>,
        value: String?,
    ): String? = if (change is Change.Set) mentions.sync(id, field, value) else value

    private fun renamed(
        current: Organization,
        valid: Validated,
    ): Boolean =
        NameKey.of(current.name) != NameKey.of(valid.name) ||
            current.disambiguator?.let(NameKey::of) != valid.disambiguator?.let(NameKey::of)
}

/**
 * FR-013 of spec 007: stores a text rewritten because a mention changed (a rename or a deletion), without touching
 * `updatedAt`, and reindexes the organization. The links do not change.
 */
class RewriteOrganizationText(
    private val repository: OrganizationRepository,
    private val indexer: OrganizationSearchIndexer,
    private val knowledge: OrganizationCommonKnowledge,
    private val transactions: TransactionRunner,
) {
    /** Throws [OrganizationNotFound], or [IllegalArgumentException] for a [field] an organization has no text for. */
    operator fun invoke(
        id: Uuid,
        field: MentionField,
        markdown: String,
    ) {
        transactions.inTransaction {
            val current = repository.requireOrg(id)
            val rewritten =
                when (field) {
                    MentionField.DESCRIPTION -> current.copy(description = markdown)
                    MentionField.SECRET -> current.copy(secret = markdown)
                    else -> throw IllegalArgumentException("An organization has no text '${field.stored}'")
                }
            repository.update(rewritten)
            indexer.index(searchDocumentOf(rewritten, knowledge))
        }
    }
}

/** FR-012: the types already used in the campaign that start with the typed text, at most 20, sorted. */
class SuggestOrganizationTypes(
    private val repository: OrganizationRepository,
) {
    operator fun invoke(prefix: String): List<String> {
        val key = NameKey.of(prefix).value
        return repository
            .allTypes()
            .filter { NameKey.of(it).value.startsWith(key) }
            .groupBy { NameKey.of(it) }
            .map { (typeKey, variants) -> typeKey.value to variants.min() }
            .sortedBy { it.first }
            .map { it.second }
            .take(MAX_SUGGESTIONS)
    }
}
