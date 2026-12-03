// SPDX-License-Identifier: AGPL-3.0-or-later
// FR-012: the frontend type check must fail when the code uses an endpoint or a field that is not
// in openapi/openapi.json. Nothing here runs; it only has to type-check.
//  - Each `@ts-expect-error` must keep failing: if the contract ever gains the item, the directive
//    becomes "unused" and `tsc` fails.
//  - The lines without the directive must keep compiling: if the contract drops or renames the
//    item, `tsc` fails.
import { apiClient } from "./client";
import type { components, paths } from "./schema";

type AppInfo = components["schemas"]["AppInfo"];

// @ts-expect-error the contract has no field `nonExistentField`
export type MissingField = AppInfo["nonExistentField"];

// @ts-expect-error the contract has no path `/api/non-existent`
export type MissingPath = paths["/api/non-existent"];

export type ExistingFields = [AppInfo["name"], AppInfo["version"]];

export async function contractFixture(): Promise<void> {
  // @ts-expect-error the contract has no path `/api/non-existent`
  await apiClient.GET("/api/non-existent");
  await apiClient.GET("/api/system/info");
}
