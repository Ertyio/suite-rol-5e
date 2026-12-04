// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test } from "@playwright/test";
import { readFileSync } from "node:fs";
import es from "../src/i18n/es.json" with { type: "json" };

// @ui scenario "La página de inicio muestra el nombre y la versión" of
// tests/acceptance/features/system/system-info.feature (spec 001 §6), run on the production build
// served by Ktor: FR-009 (static serving, index.html fallback) and
// FR-010 (the page shows what GET /api/system/info returns).

const gradleVersion = /^version=(.+)$/m.exec(readFileSync("../gradle.properties", "utf8"))?.[1];

test("the home page shows the name and the version served by the API", async ({
  page,
  request,
}) => {
  const info = await (await request.get("/api/system/info")).json();
  expect(info.version).toBe(gradleVersion);

  await page.goto("/");

  await expect(page).toHaveTitle(es.app.title);
  await expect(page.getByTestId("system-name")).toHaveText(info.name);
  await expect(page.getByTestId("system-version")).toHaveText(gradleVersion ?? "");
});

test("an unknown client-side path gets the app, which renders its not-found page (FR-009 fallback)", async ({
  page,
}) => {
  await page.goto("/campaigns/x");

  await expect(page.getByText(es.notFound.title)).toBeVisible();
});

test("an unknown API path is a Problem Details 404, not the app", async ({ request }) => {
  const response = await request.get("/api/does-not-exist");

  expect(response.status()).toBe(404);
  expect(response.headers()["content-type"]).toContain("application/problem+json");
});
