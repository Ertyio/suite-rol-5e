// SPDX-License-Identifier: AGPL-3.0-or-later

// Pure Kotlin domain/application modules (TD-07, TD-08). The import restriction (stdlib and
// kotlinx only) is enforced by the Konsist rules in tests/architecture, not by Gradle.
// Mutation testing (PIT, report mode) comes from suite.mutation (spec 001 T10).
plugins {
    id("suite.kotlin-base")
    id("suite.mutation")
}
