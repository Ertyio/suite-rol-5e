// SPDX-License-Identifier: AGPL-3.0-or-later
import { createMemoryHistory } from "@tanstack/react-router";
import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import es from "../i18n/es.json";
import { AppProviders } from "./AppProviders";
import { createAppRouter } from "./router";

describe("NotFoundPage", () => {
  it("shows the catalog text at an unknown path", async () => {
    vi.stubGlobal("fetch", () =>
      Promise.resolve(
        Response.json(
          { type: "urn:suite-rol-5e:problem:not-found", title: "Not found", status: 404 },
          { status: 404 },
        ),
      ),
    );
    const router = createAppRouter(createMemoryHistory({ initialEntries: ["/campaigns/x"] }));
    render(<AppProviders router={router} />);

    expect(await screen.findByText(es.notFound.title)).toBeInTheDocument();
  });
});
