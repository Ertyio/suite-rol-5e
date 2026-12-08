// SPDX-License-Identifier: AGPL-3.0-or-later
import { useRouter, type AnyRouter } from "@tanstack/react-router";
import { useCallback, useReducer, useSyncExternalStore } from "react";

/** State field that survives a `replace` (a PC tab change): the entry keeps the UI state it had (spec 011 FR-015). */
export const UI_KEY = "uiKey";

interface EntryLocation {
  href: string;
  state: Record<string, unknown>;
}

/** The key of the history entry: the UI key if the entry was replaced, else the router's own entry key. */
export function entryKeyOf(location: EntryLocation): string {
  const state = location.state;
  const key = state[UI_KEY] ?? state.__TSR_key;
  return typeof key === "string" ? key : location.href;
}

const NO_ROUTER = "no-router";
const prefix = "entry-state:";
const orderKey = "entry-state-order";
/** How many history entries keep their state; the least recently written are dropped (spec 011 review F8). */
export const MAX_ENTRIES = 50;

function prune(entryKey: string) {
  try {
    const order = (JSON.parse(sessionStorage.getItem(orderKey) ?? "[]") as string[]).filter(
      (key) => key !== entryKey,
    );
    order.push(entryKey);
    while (order.length > MAX_ENTRIES) sessionStorage.removeItem(prefix + (order.shift() ?? ""));
    sessionStorage.setItem(orderKey, JSON.stringify(order));
  } catch {
    // Storage blocked: nothing to prune.
  }
}

function read(entryKey: string): Record<string, unknown> {
  try {
    return JSON.parse(sessionStorage.getItem(prefix + entryKey) ?? "{}") as Record<string, unknown>;
  } catch {
    return {};
  }
}

function write(entryKey: string, id: string, value: unknown) {
  try {
    sessionStorage.setItem(prefix + entryKey, JSON.stringify({ ...read(entryKey), [id]: value }));
    prune(entryKey);
  } catch {
    // Storage full or blocked: the state is then kept only until the page is left.
  }
}

/** The key of the current history entry; stable while the entry is shown, new for every pushed entry. */
export function useEntryKey(): string {
  const router = useRouter({ warn: false }) as AnyRouter | undefined;
  const subscribe = useCallback(
    (onChange: () => void) => (router ? router.history.subscribe(onChange) : () => {}),
    [router],
  );
  return useSyncExternalStore(subscribe, () =>
    router ? entryKeyOf(router.history.location as unknown as EntryLocation) : NO_ROUTER,
  );
}

/**
 * UI state kept per history entry (spec 011 FR-015): "Ver todos", unfolded rows. Going back or forward finds the
 * state of the entry again; a page opened from a link is a new entry and starts with `initial`.
 * `id` must be stable and unique within the entry; the value must be JSON-serialisable.
 */
export function useEntryState<T>(
  id: string,
  initial: T,
): [T, (next: T | ((current: T) => T)) => void] {
  const entryKey = useEntryKey();
  const [, refresh] = useReducer((count: number) => count + 1, 0);
  const stored = read(entryKey);
  const value = id in stored ? (stored[id] as T) : initial;
  const set = (next: T | ((current: T) => T)) => {
    const current = (id in read(entryKey) ? read(entryKey)[id] : initial) as T;
    write(entryKey, id, typeof next === "function" ? (next as (current: T) => T)(current) : next);
    refresh();
  };
  return [value, set];
}
