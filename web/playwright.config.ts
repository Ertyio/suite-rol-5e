// SPDX-License-Identifier: AGPL-3.0-or-later
import { defineConfig, devices } from "@playwright/test";
import { mkdtempSync } from "node:fs";
import { createServer } from "node:net";
import { tmpdir } from "node:os";
import { join } from "node:path";

// Starts the installed distribution (`./gradlew :apps:api:installDist`, which packages web/dist)
// on a free loopback port with a throwaway data folder. No network access is needed (NFR-001).
async function freePort(): Promise<number> {
  const server = createServer();
  await new Promise<void>((resolve) => server.listen(0, "127.0.0.1", resolve));
  const address = server.address();
  await new Promise((resolve) => server.close(resolve));
  if (address === null || typeof address === "string") throw new Error("no free port");
  return address.port;
}

// Workers re-evaluate this file; the environment (inherited by them) keeps the values stable.
process.env.E2E_PORT ??= String(await freePort());
process.env.E2E_DATA_DIR ??= mkdtempSync(join(tmpdir(), "suite-rol-5e-e2e-"));
const port = process.env.E2E_PORT;
const dataDir = process.env.E2E_DATA_DIR;
const launcher = process.platform === "win32" ? "api.bat" : "api";

export default defineConfig({
  testDir: "./e2e",
  fullyParallel: true,
  // The backend keeps one campaign database open and switches under one lock; each test has its own campaign, so
  // many local workers (half the cores by default) queue a sheet's requests past the 5 s expectations. CI keeps
  // Playwright's default.
  workers: process.env.CI ? undefined : 4,
  forbidOnly: Boolean(process.env.CI),
  reporter: "list",
  use: { baseURL: `http://127.0.0.1:${port}` },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
  webServer: {
    command: `"../apps/api/build/install/api/bin/${launcher}" --port ${port} --data-dir "${dataDir}"`,
    url: `http://127.0.0.1:${port}/api/system/info`,
    reuseExistingServer: false,
    timeout: 60_000,
  },
});
