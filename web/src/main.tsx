// SPDX-License-Identifier: AGPL-3.0-or-later
import "@mantine/core/styles.css";
import "@mantine/tiptap/styles.css";
import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { AppProviders } from "./app/AppProviders";
import { applyDocumentTitle } from "./app/documentTitle";
import { createAppRouter } from "./app/router";

applyDocumentTitle();

const container = document.getElementById("root");
if (!container) throw new Error("Missing #root element");

createRoot(container).render(
  <StrictMode>
    <AppProviders router={createAppRouter()} />
  </StrictMode>,
);
