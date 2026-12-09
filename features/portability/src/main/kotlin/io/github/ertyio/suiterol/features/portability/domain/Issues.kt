// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.features.portability.domain

/**
 * A problem of a package (spec 013 FR-017, FR-019): the [path] of the file in the package, the [line] when there is
 * one, and what is wrong in Spanish.
 */
data class PackageIssue(
    val path: String,
    val line: Int?,
    val message: String,
)

/** What checking a package found: [errors] stop the import, [warnings] do not. Both are sorted by path then line. */
data class PackageReport(
    val errors: List<PackageIssue>,
    val warnings: List<PackageIssue>,
) {
    /** True when nothing stops the import. */
    val importable: Boolean get() = errors.isEmpty()
}

/** Collects the issues of one reading, then sorts them (spec 013 FR-017). */
class IssueSink {
    private val errorList = mutableListOf<PackageIssue>()
    private val warningList = mutableListOf<PackageIssue>()

    /** Whether an error was recorded. */
    val hasErrors: Boolean get() = errorList.isNotEmpty()

    /** The paths of the files that have an error. */
    val errorPaths: Set<String> get() = errorList.map { it.path }.toSet()

    /** Records an error. */
    fun error(
        path: String,
        line: Int?,
        message: String,
    ) {
        errorList += PackageIssue(path, line, message)
    }

    /** Records a warning. */
    fun warning(
        path: String,
        line: Int?,
        message: String,
    ) {
        warningList += PackageIssue(path, line, message)
    }

    /** The report, sorted by path then line (no line first), without repeated issues. */
    fun report(): PackageReport = PackageReport(sorted(errorList), sorted(warningList))

    private fun sorted(issues: List<PackageIssue>): List<PackageIssue> =
        issues
            .distinct()
            .sortedWith(compareBy<PackageIssue> { it.path }.thenBy { it.line ?: 0 }.thenBy { it.message })
}
