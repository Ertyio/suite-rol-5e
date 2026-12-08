// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  createMemoryHistory,
  createRootRoute,
  createRoute,
  createRouter,
  Outlet,
  RouterProvider,
} from "@tanstack/react-router";
import { MantineProvider } from "@mantine/core";
import { act, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { I18nextProvider } from "react-i18next";
import { beforeEach, describe, expect, it } from "vitest";
import { HistoryButtons } from "./HistoryButtons";
import { trackHistory } from "./historyPosition";
import { i18n } from "./i18n";
import { MAX_ENTRIES, UI_KEY, useEntryState } from "./useEntryState";

function Toggle() {
  const [open, setOpen] = useEntryState("row", false);
  return (
    <button type="button" onClick={() => setOpen(!open)}>
      {open ? "abierta" : "cerrada"}
    </button>
  );
}

function setup() {
  const root = createRootRoute({
    component: () => (
      <>
        <HistoryButtons />
        <Outlet />
      </>
    ),
  });
  const page = (path: string) =>
    createRoute({ getParentRoute: () => root, path, component: Toggle });
  const router = createRouter({
    routeTree: root.addChildren([page("/a"), page("/b")]),
    history: createMemoryHistory({ initialEntries: ["/a"] }),
  });
  trackHistory(router.history);
  render(
    <MantineProvider>
      <I18nextProvider i18n={i18n}>
        <RouterProvider router={router} />
      </I18nextProvider>
    </MantineProvider>,
  );
  return router;
}

beforeEach(() => sessionStorage.clear());

describe("useEntryState (spec 011 FR-015)", () => {
  it("restores the state on back and forward, and starts a link-opened entry at the initial value", async () => {
    const user = userEvent.setup();
    const router = setup();
    await user.click(await screen.findByRole("button", { name: "cerrada" }));
    expect(screen.getByRole("button", { name: "abierta" })).toBeInTheDocument();

    await act(async () => router.history.push("/b"));
    expect(await screen.findByRole("button", { name: "cerrada" })).toBeInTheDocument();

    await act(async () => router.history.back());
    expect(await screen.findByRole("button", { name: "abierta" })).toBeInTheDocument();

    await act(async () => router.history.push("/b"));
    await act(async () => router.history.push("/a"));
    expect(await screen.findByRole("button", { name: "cerrada" })).toBeInTheDocument();
  });

  it("prunes the oldest entries beyond the bound and keeps the newest", async () => {
    const user = userEvent.setup();
    const router = setup();
    for (let index = 0; index < MAX_ENTRIES; index++) {
      sessionStorage.setItem(`entry-state:old-${index}`, '{"row":true}');
    }
    sessionStorage.setItem(
      "entry-state-order",
      JSON.stringify(Array.from({ length: MAX_ENTRIES }, (_, index) => `old-${index}`)),
    );
    await user.click(await screen.findByRole("button", { name: "cerrada" }));
    const stateKeys = Object.keys(sessionStorage).filter((key) => key.startsWith("entry-state:"));
    expect(stateKeys).toHaveLength(MAX_ENTRIES);
    expect(sessionStorage.getItem("entry-state:old-0")).toBeNull();
    expect(sessionStorage.getItem("entry-state:old-1")).not.toBeNull();
    expect(stateKeys).toContain(`entry-state:${router.history.location.state.__TSR_key}`);
  });

  it("keeps the state when the entry is replaced with its UI key (a PC tab change)", async () => {
    const user = userEvent.setup();
    const router = setup();
    await user.click(await screen.findByRole("button", { name: "cerrada" }));
    const key = router.history.location.state.__TSR_key;

    await act(async () =>
      router.history.replace("/a", { ...router.history.location.state, [UI_KEY]: key }),
    );
    expect(await screen.findByRole("button", { name: "abierta" })).toBeInTheDocument();
  });
});

describe("HistoryButtons (spec 011 FR-014)", () => {
  it("disables 'Atrás' and 'Adelante' at the ends of the history and enables them in between", async () => {
    const router = setup();
    const back = await screen.findByRole("button", { name: "Atrás" });
    const forward = screen.getByRole("button", { name: "Adelante" });
    expect(back).toBeDisabled();
    expect(forward).toBeDisabled();

    await act(async () => router.history.push("/b"));
    expect(back).toBeEnabled();
    expect(forward).toBeDisabled();

    await act(async () => router.history.back());
    expect(back).toBeDisabled();
    expect(forward).toBeEnabled();

    await act(async () => router.history.forward());
    expect(forward).toBeDisabled();
  });

  it("disables 'Adelante' again after a new page is opened from an earlier one", async () => {
    const router = setup();
    await act(async () => router.history.push("/b"));
    await act(async () => router.history.back());
    await act(async () => router.history.push("/b"));
    expect(screen.getByRole("button", { name: "Adelante" })).toBeDisabled();
    expect(screen.getByRole("button", { name: "Atrás" })).toBeEnabled();
  });
});
