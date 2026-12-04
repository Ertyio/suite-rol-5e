// SPDX-License-Identifier: AGPL-3.0-or-later
import { describe, expect, it } from "vitest";
import es from "../i18n/es.json";
import { applyDocumentTitle } from "./documentTitle";

describe("applyDocumentTitle", () => {
  it("sets document.title to the catalog text", () => {
    document.title = "";

    applyDocumentTitle();

    expect(document.title).toBe(es.app.title);
  });
});
