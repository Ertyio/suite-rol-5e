// SPDX-License-Identifier: AGPL-3.0-or-later
import { expect, test, type APIRequestContext } from "@playwright/test";
import { randomUUID } from "node:crypto";

// @T08 @ui scenarios of spec 005, run on the production build:
// - links/memberships.feature "Crear un miembro nuevo desde el selector", "Crear una organización nueva desde la
//   ficha de un PNJ", "Crear una ubicación nueva donde opera la organización" and "Un nombre repetido al crear
//   desde el selector pide distintivo" (FR-027)
// - links/attitudes.feature "Sin indicar pide confirmación antes de borrar la nota" and "Sin indicar no pide
//   confirmación si no hay nota" (FR-011)
// Every test creates its own campaign with a unique name.

async function createCampaign(request: APIRequestContext) {
  const created = await request.post("/api/campaigns", {
    data: { name: `La Costa Rota ${randomUUID()}` },
  });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function create(
  request: APIRequestContext,
  campaignId: string,
  resource: string,
  data: Record<string, unknown>,
) {
  const created = await request.post(`/api/campaigns/${campaignId}/${resource}`, { data });
  expect(created.status()).toBe(201);
  return (await created.json()).id as string;
}

async function list(request: APIRequestContext, campaignId: string, resource: string) {
  const response = await request.get(`/api/campaigns/${campaignId}/${resource}`);
  expect(response.status()).toBe(200);
  return (await response.json()) as { name: string }[];
}

test("a new member is created from the selector and linked at once, staying on the sheet (FR-027)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });

  await page.goto(`/campaigns/${campaignId}/organizations/${gremio}`);
  await page.getByRole("button", { name: "Añadir miembro" }).click();
  await page.keyboard.type("Brunilda");
  await expect(page.getByRole("option", { name: "Crear PNJ «Brunilda»" })).toBeVisible();
  await expect(page.getByRole("option", { name: "Crear PJ «Brunilda»" })).toBeVisible();
  await page.getByRole("option", { name: "Crear PNJ «Brunilda»" }).click();

  const dialog = page.getByRole("dialog", { name: "Nuevo PNJ" });
  await expect(dialog.getByLabel("Nombre")).toHaveValue("Brunilda");
  await dialog.getByRole("button", { name: "Crear" }).click();

  await expect(
    page.getByTestId("organization-members").getByRole("link", { name: "Brunilda" }),
  ).toBeVisible();
  await expect(page.getByTestId("organization-heading")).toHaveText("Gremio de la Marea");
  await expect(page).toHaveURL(new RegExp(`/organizations/${gremio}$`));
});

test("a new organization is created from an NPC sheet and linked (FR-027)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  await page.getByRole("button", { name: "Añadir organización" }).click();
  await page.keyboard.type("Hermandad del Faro");
  await page.getByRole("option", { name: "Crear organización «Hermandad del Faro»" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();

  await expect(
    page.getByRole("region", { name: "Organizaciones" }).getByText("Hermandad del Faro"),
  ).toBeVisible();
  expect((await list(request, campaignId, "organizations")).map((o) => o.name)).toContain(
    "Hermandad del Faro",
  );
});

test("a new location is created where the organization operates (FR-027)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const gremio = await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });

  await page.goto(`/campaigns/${campaignId}/organizations/${gremio}`);
  await page.getByRole("button", { name: "Añadir ubicación" }).click();
  await page.keyboard.type("Muelle Viejo");
  await page.getByRole("option", { name: "Crear ubicación «Muelle Viejo»" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();

  await expect(
    page.getByTestId("organization-locations").getByRole("link", { name: "Muelle Viejo" }),
  ).toBeVisible();
});

test("a repeated name from the selector asks for a disambiguator (FR-027)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  await create(request, campaignId, "npcs", { name: "Elira" });
  const gremio = await create(request, campaignId, "organizations", { name: "Gremio de la Marea" });

  await page.goto(`/campaigns/${campaignId}/organizations/${gremio}`);
  await page.getByRole("button", { name: "Añadir miembro" }).click();
  await page.keyboard.type("Elira");
  await page.getByRole("option", { name: "Crear PNJ «Elira»" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Crear" }).click();

  const duplicate = page.getByRole("dialog");
  await expect(duplicate.getByTestId("duplicate-matches")).toContainText("Elira");
  await expect(duplicate.getByLabel("Distintivo")).toBeVisible();

  await duplicate.getByLabel("Distintivo").fill("del puerto");
  await duplicate.getByRole("button", { name: "Continuar con este distintivo" }).click();
  await expect(
    page.getByTestId("organization-members").getByRole("link", { name: /Elira \(del puerto\)/ }),
  ).toBeVisible();
});

test("'Sin indicar' asks before deleting a note and cancelling restores the value (FR-011)", async ({
  page,
  request,
}) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const set = await request.put(`/api/campaigns/${campaignId}/npcs/${elira}/attitudes/${kael}`, {
    data: { value: "DISTRUSTS", note: "Le pilló mintiendo" },
  });
  expect(set.status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  const row = page.getByTestId("attitude-row");
  await row.getByLabel("Actitud hacia Kael").selectOption({ label: "Sin indicar" });
  const dialog = page.getByRole("dialog");
  await expect(dialog).toContainText("se borrarán la actitud y su nota");
  await dialog.getByRole("button", { name: "Cancelar" }).click();
  await expect(dialog).toHaveCount(0);
  await expect(row.getByLabel("Actitud hacia Kael")).toHaveValue("DISTRUSTS");
  await expect(row.getByLabel("Nota sobre Kael")).toHaveValue("Le pilló mintiendo");

  await row.getByLabel("Actitud hacia Kael").selectOption({ label: "Sin indicar" });
  await page.getByRole("dialog").getByRole("button", { name: "Borrar" }).click();
  await expect(row.getByLabel("Actitud hacia Kael")).toHaveValue("");
  await expect(row.getByLabel("Nota sobre Kael")).toHaveValue("");
  await expect
    .poll(
      async () =>
        (await (await request.get(`/api/campaigns/${campaignId}/npcs/${elira}/attitudes`)).json())
          .length,
    )
    .toBe(0);
});

test("'Sin indicar' does not ask when there is no note (FR-011)", async ({ page, request }) => {
  const campaignId = await createCampaign(request);
  const elira = await create(request, campaignId, "npcs", { name: "Elira" });
  const kael = await create(request, campaignId, "player-characters", { name: "Kael" });
  const set = await request.put(`/api/campaigns/${campaignId}/npcs/${elira}/attitudes/${kael}`, {
    data: { value: "TRUSTS" },
  });
  expect(set.status()).toBe(200);

  await page.goto(`/campaigns/${campaignId}/npcs/${elira}`);
  const row = page.getByTestId("attitude-row");
  await row.getByLabel("Actitud hacia Kael").selectOption({ label: "Sin indicar" });
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await expect(row.getByLabel("Actitud hacia Kael")).toHaveValue("");
});
