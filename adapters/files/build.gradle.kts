// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-adapter")
}

dependencies {
    implementation(project(":features:images"))
    implementation(project(":features:portability"))
}
