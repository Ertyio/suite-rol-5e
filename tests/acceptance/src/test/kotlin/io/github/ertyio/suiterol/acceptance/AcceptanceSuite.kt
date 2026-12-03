// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.acceptance

import org.junit.platform.suite.api.IncludeEngines
import org.junit.platform.suite.api.SelectDirectories
import org.junit.platform.suite.api.Suite

/** Entry point: runs every `.feature` under `tests/acceptance/features` with the Cucumber engine. */
@Suite
@IncludeEngines("cucumber")
@SelectDirectories("features")
class AcceptanceSuite
