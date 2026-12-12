// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-domain")
}

dependencies {
    api(project(":core:entity-graph"))
    api(project(":core:campaign"))
}
