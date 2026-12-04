// SPDX-License-Identifier: AGPL-3.0-or-later
import { i18n } from "./i18n";

/** Sets the page title from the i18n catalog (the title in index.html is intentionally empty). */
export function applyDocumentTitle(doc: Document = document): void {
  doc.title = i18n.t("app.title");
}
