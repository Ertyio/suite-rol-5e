// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext, type Page } from "@playwright/test";
import { randomUUID } from "node:crypto";
import { existsSync, readdirSync, readFileSync, statSync } from "node:fs";
import { join, relative, sep } from "node:path";
import { fileURLToPath } from "node:url";
import { writeZip } from "./zip";

// @T05 @ui scenarios of spec 018, run on the production build, from tests/acceptance/features/portability/
// test-campaign.feature (the DM walkthrough of specs/018-test-campaigns/decisions.md):
// - "De la Aguja del Alba a su mundo"
// - "Alias, negrita y homónimos"
// Every test zips the unpacked campaign (tools/campaign-packages/la-costa-rota) with ./zip.ts and imports it through the
// API under a unique name, so the tests can run in parallel. The campaign is written in T04 and the selectors of the
// sheets are confirmed in T05: until then the tests are skipped.

const CAMPAIGN_DIR = fileURLToPath(
  new URL("../../tools/campaign-packages/la-costa-rota", import.meta.url),
);
const CONTENT_READY = false; // T05 sets it to true when the content (T04) and the screens have been checked together.

function filesOf(dir: string): string[] {
  return readdirSync(dir).flatMap((entry) => {
    const path = join(dir, entry);
    return statSync(path).isDirectory() ? filesOf(path) : [path];
  });
}

/** The package of the folder, with the campaign name made unique. Returns the new campaign id and name. */
async function importCampaign(request: APIRequestContext) {
  const name = `La Costa Rota ${randomUUID()}`;
  const files = new Map<string, Buffer>();
  for (const path of filesOf(CAMPAIGN_DIR).filter((file) => file.endsWith(".md"))) {
    const key = relative(CAMPAIGN_DIR, path).split(sep).join("/");
    const text = readFileSync(path, "utf8");
    files.set(
      key,
      Buffer.from(
        key === "Campaña.md" ? text.replace("nombre: La Costa Rota", `nombre: ${name}`) : text,
        "utf8",
      ),
    );
  }
  const response = await request.post("/api/campaigns/import", {
    multipart: {
      file: { name: "paquete.zip", mimeType: "application/zip", buffer: writeZip(files) },
    },
  });
  expect(response.status()).toBe(201);
  const body = await response.json();
  expect(body.warnings).toEqual([]);
  return { campaignId: body.campaign.id as string, name };
}

async function search(page: Page, text: string) {
  await page.keyboard.press("Control+K");
  const dialog = page.getByRole("dialog", { name: "Buscar" });
  await dialog.getByRole("combobox").fill(text);
  return dialog;
}

const main = (page: Page) => page.getByRole("main");
const headerBack = (page: Page) => page.getByRole("button", { name: "Atrás", exact: true });

test.describe("La Costa Rota", () => {
  // eslint-disable-next-line playwright/no-skipped-test -- skipped on purpose until T05 (see the header)
  test.skip(
    !CONTENT_READY || !existsSync(CAMPAIGN_DIR),
    "T05: the content of T04 and the screens are checked together",
  );

  test("De la Aguja del Alba a su mundo", async ({ page, request }) => {
    const { campaignId } = await importCampaign(request);
    await page.goto(`/campaigns/${campaignId}/npcs`);

    const dialog = await search(page, "Aguja");
    await dialog
      .getByRole("option", { name: /Aguja del Alba/ })
      .first()
      .click();
    await expect(page.getByRole("heading", { name: "Aguja del Alba" }).first()).toBeVisible();
    // Who has it, and no location.
    await expect(main(page)).toContainText("Yvaine Torsk");
    await expect(page.getByRole("region", { name: /Ubicaciones/ })).toHaveCount(0);

    // Under its relations, the Orden that claims it.
    const relations = page.getByRole("region", { name: /Relaciones/ });
    await relations
      .getByRole("link", { name: /Orden del Segundo Faro/ })
      .first()
      .click();
    await expect(
      page.getByRole("heading", { name: "Orden del Segundo Faro" }).first(),
    ).toBeVisible();

    // From the Orden, the concept it spreads, and the information that mentions it.
    await main(page).getByRole("link", { name: "Doctrina de la Segunda Luz" }).first().click();
    await expect(
      page.getByRole("heading", { name: "Doctrina de la Segunda Luz" }).first(),
    ).toBeVisible();
    const mentioned = page.getByRole("region", { name: /Mencionad[ao] en/ });
    await expect(mentioned.getByRole("link", { name: "La luz que no responde" })).toBeVisible();

    // "Atrás", step by step, back to the Aguja.
    await headerBack(page).click();
    await expect(
      page.getByRole("heading", { name: "Orden del Segundo Faro" }).first(),
    ).toBeVisible();
    await headerBack(page).click();
    await expect(page.getByRole("heading", { name: "Aguja del Alba" }).first()).toBeVisible();
  });

  test("Alias, negrita y homónimos", async ({ page, request }) => {
    const { campaignId } = await importCampaign(request);
    await page.goto(`/campaigns/${campaignId}/npcs`);

    // The Compañía is found by its alias; in its description the alias is marked and the bold is not an alias.
    let dialog = await search(page, "Tintados");
    await dialog
      .getByRole("option", { name: /Compañía Cartográfica de Puerto Gris/ })
      .first()
      .click();
    await expect(
      page.getByRole("heading", { name: "Compañía Cartográfica de Puerto Gris" }).first(),
    ).toBeVisible();
    const description = page.getByRole("textbox", { name: "Descripción" });
    await expect(description.locator("[data-alias]", { hasText: "los Tintados" })).toBeVisible();
    await expect(description.locator("strong", { hasText: "Casa Ledrán" })).toBeVisible();
    await expect(description.locator("[data-alias]", { hasText: "Casa Ledrán" })).toHaveCount(0);

    // "Maren": two NPCs told apart by their distintivo, and the islet.
    await page.keyboard.press("Escape");
    dialog = await search(page, "Maren");
    await expect(dialog.getByRole("option", { name: /Maren \(herrera\)/ })).toBeVisible();
    await expect(dialog.getByRole("option", { name: /Maren \(barquera\)/ })).toBeVisible();
    await expect(dialog.getByRole("option", { name: /^Ubicación Maren/ })).toBeVisible();

    // The information item mentions the three, and each mention opens its own sheet.
    await dialog
      .getByRole("option", { name: /No confundir a las Maren/ })
      .first()
      .click();
    const text = page.getByRole("textbox", { name: "Texto" });
    for (const [mention, heading] of [
      ["Maren (herrera)", /Maren/],
      ["Maren (barquera)", /Maren/],
      ["Maren", /Maren/],
    ] as const) {
      await text.getByRole("link", { name: mention, exact: true }).first().click();
      await expect(page.getByRole("heading", { name: heading }).first()).toBeVisible();
      await headerBack(page).click();
      await expect(
        page.getByRole("heading", { name: "No confundir a las Maren" }).first(),
      ).toBeVisible();
    }
  });
});
