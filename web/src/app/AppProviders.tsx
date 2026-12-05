// SPDX-License-Identifier: AGPL-3.0-or-later
import { MantineProvider } from "@mantine/core";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider, type AnyRouter } from "@tanstack/react-router";
import { useState } from "react";
import { I18nextProvider } from "react-i18next";
import { CreateEntityContext } from "../components/CreateEntityContext";
import { renderCreateEntityDialog } from "./createEntityDialogs";
import { i18n } from "./i18n";

export function AppProviders({ router }: { router: AnyRouter }) {
  const [queryClient] = useState(
    () => new QueryClient({ defaultOptions: { queries: { retry: false } } }),
  );
  return (
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={queryClient}>
        <MantineProvider>
          <CreateEntityContext.Provider value={renderCreateEntityDialog}>
            <RouterProvider router={router} />
          </CreateEntityContext.Provider>
        </MantineProvider>
      </QueryClientProvider>
    </I18nextProvider>
  );
}
