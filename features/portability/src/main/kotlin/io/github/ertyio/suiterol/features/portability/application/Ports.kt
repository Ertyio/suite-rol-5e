// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.application

import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.MentionField
import io.github.ertyio.suiterol.core.entitygraph.PortableContributor
import io.github.ertyio.suiterol.core.entitygraph.TransactionRunner
import io.github.ertyio.suiterol.features.portability.domain.PackageImage
import kotlin.time.Instant
import kotlin.uuid.Uuid
import io.github.ertyio.suiterol.core.entitygraph.PackageEntry as TypePlacement

/** The bytes of an upload, read in chunks (a `fun interface` over byte arrays: the module needs no I/O library). */
fun interface PackageInput {
    /** Reads up to `buffer.size` bytes into [buffer] and returns how many, or -1 at the end. */
    fun read(buffer: ByteArray): Int
}

/** Where the bytes of a package go. */
fun interface PackageOutput {
    /** Writes [length] bytes of [buffer] starting at [offset]. */
    fun write(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    )
}

/** An entry of a received package: its [path] as written, whether it is a [directory] and whether it is [unsafe]. */
data class PackageEntry(
    val path: String,
    val directory: Boolean,
    val size: Long,
    val unsafe: Boolean,
)

/** A package received and kept in a temporary file; closing it deletes the file (spec 013 plan 2.4). */
interface ReceivedPackage : AutoCloseable {
    /** The entries of the archive; throws [DamagedPackage] when it is not a readable archive or is too big. */
    fun entries(): List<PackageEntry>

    /** The text of the entry [path] in UTF-8 without BOM; throws [EntryTooLarge] over 10 MiB, [DamagedPackage]. */
    fun text(path: String): String

    /** At most `limit + 1` bytes of the entry [path]: more than [limit] means it is too big. */
    fun bytes(
        path: String,
        limit: Long,
    ): ByteArray
}

/** A package written to a temporary file; closing it deletes the file. */
interface BuiltPackage : AutoCloseable {
    /** The size of the archive in bytes. */
    val size: Long

    /** Writes the whole archive to [output]. */
    fun writeTo(output: PackageOutput)
}

/**
 * Writes the entries of a package in call order, each with the same fixed time (spec 013 FR-011). Closing it before
 * [finish] drops the unfinished file.
 */
interface PackageBuilder : AutoCloseable {
    /** Adds the text file [path]. */
    fun text(
        path: String,
        content: String,
    )

    /** Adds the file [path] with [content]. */
    fun bytes(
        path: String,
        content: ByteArray,
    )

    /** Closes the archive and returns it. */
    fun finish(): BuiltPackage
}

/** Port of the zip archives, implemented in `adapters/files` (spec 013 plan 2.4). */
interface PackageArchives {
    /** Copies [input] to a temporary file, stopping at `limit + 1` bytes with [PackageTooLarge]. */
    fun receive(
        input: PackageInput,
        limit: Long,
    ): ReceivedPackage

    /** A new package to write. */
    fun newPackage(): PackageBuilder
}

/** The result of checking the bytes of an image of a package. */
sealed interface ImageCheck {
    /** A PNG, JPEG or WebP; [extension] is the one of its format. */
    data class Valid(
        val extension: String,
    ) : ImageCheck

    /** Not an acceptable image; [message] is Spanish (spec 013 FR-017). */
    data class Invalid(
        val message: String,
    ) : ImageCheck
}

/** The images of a campaign for export and import (spec 013 plan 2.3), wired to `features/images`. */
interface PackageImages {
    /** Every image of the campaign, in id order. */
    fun all(): List<PackageImage>

    /** The bytes of the image [id]. */
    fun bytes(id: Uuid): ByteArray

    /** Whether [bytes] are an acceptable image (format by content, size); needs no campaign. */
    fun check(bytes: ByteArray): ImageCheck

    /** The digest of [bytes] (SHA-256 in hex); needs no campaign. */
    fun digest(bytes: ByteArray): String

    /** Stores an image keeping its [id] and [uploadedAt]. */
    fun import(
        id: Uuid,
        name: String,
        uploadedAt: Instant,
        bytes: ByteArray,
    )
}

/** Rebuilds the mention links of a text after an import (the port is wired to `SyncMentions`). */
fun interface MentionLinks {
    /** Replaces the mention links of the text [field] of [ref] by those of [markdown]. */
    fun sync(
        ref: EntityRef,
        field: MentionField,
        markdown: String,
    )
}

/** Rebuilds what is derived from the entities after an import. */
fun interface CampaignIndex {
    /** Reindexes every search document and rebuilds the relation index. */
    fun rebuild()
}

/** The name and description of a campaign. */
data class CampaignInfo(
    val name: String,
    val description: String?,
)

/**
 * What one campaign offers to export and import it: its contributors, listed owners first in dependency order
 * (classes, locations, organizations, NPCs, PCs, information) and then those of links and knowledge (they are written
 * to in that order), its images, a transaction runner, the mention sync and the index rebuild.
 */
interface PortingContext {
    /** The campaign's name and description; null in a detached context. */
    val campaign: CampaignInfo?

    /** The contributors, in the order of the file keys and of the import. */
    val contributors: List<PortableContributor>

    /** How each entity type is placed in a package, in registration order. */
    val packageEntries: List<TypePlacement>

    /** The images; in a detached context only `check` and `digest` may be called. */
    val images: PackageImages

    /** Runs writes of several features atomically. */
    val transactions: TransactionRunner

    /** Mention sync. */
    val mentions: MentionLinks

    /** Search and relation index. */
    val index: CampaignIndex
}

/** Runs a block on a campaign with its contributors (spec 013 plan 2.3). */
interface CampaignPorting {
    /** Runs [block] on the campaign [campaignId]; an unknown campaign throws the campaign's not-found error. */
    fun <T> run(
        campaignId: Uuid,
        block: (PortingContext) -> T,
    ): T

    /**
     * Runs [block] with no campaign: to read keys and sections, to check parts (`check` never writes) and to check
     * images. Nothing is exported or imported there.
     */
    fun <T> detached(block: (PortingContext) -> T): T
}

/** A campaign created for an import: not in the list until it is published. */
data class NewCampaign(
    val id: Uuid,
    val name: String,
)

/** Creates the campaign of an import (wired to `core/campaign`, spec 013 plan 2.6). */
interface NewCampaigns {
    /** Creates the folder and the database of a campaign named [name] (or `<name> (importada)`...) out of the list. */
    fun prepare(
        name: String,
        description: String?,
    ): NewCampaign

    /** Adds the campaign to the list; the name may change if it was taken meanwhile. */
    fun publish(campaign: NewCampaign): NewCampaign

    /** Deletes the folder of a campaign that was not published. */
    fun discard(campaign: NewCampaign)
}
