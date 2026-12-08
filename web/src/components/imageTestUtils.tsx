// SPDX-License-Identifier: AGPL-3.0-or-later
import { MantineProvider } from "@mantine/core";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render } from "@testing-library/react";
import type { ReactElement } from "react";
import { I18nextProvider } from "react-i18next";
import { i18n } from "../app/i18n";

export const campaignId = "0190a000-0000-7000-8000-000000000001";
export const elira = "0190a000-0000-7000-8000-0000000000e1";
export const boceto = "0190a000-0000-7000-8000-0000000000e2";
export const cafe = "0190a000-0000-7000-8000-0000000000e3";

export function image(id: string, name: string) {
  return {
    id,
    name,
    format: "PNG",
    sizeBytes: 10,
    uploadedAt: "2026-12-08T10:00:00Z",
    usedBy: [],
  };
}

/** Renders `ui` with the providers of the app, without a router (the components under test do not link). */
export function renderWithProviders(ui: ReactElement) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={client}>
        <MantineProvider>{ui}</MantineProvider>
      </QueryClientProvider>
    </I18nextProvider>,
  );
}
