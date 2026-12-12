// SPDX-License-Identifier: AGPL-3.0-or-later
import react from "@vitejs/plugin-react";
import { defineConfig } from "vitest/config";

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      "/api": "http://127.0.0.1:4815",
    },
  },
  test: {
    environment: "jsdom",
    globals: true,
    setupFiles: ["./src/test-setup.ts"],
    testTimeout: 15000,
    // Locally the default is one worker per core but one (19 here) on 7.7 GB: right after the Gradle check, with its
    // daemons still in memory, tests timed out. Six take the same time. CI keeps the default.
    maxWorkers: process.env.CI ? undefined : 6,
    include: ["src/**/*.test.{ts,tsx}"],
  },
});
