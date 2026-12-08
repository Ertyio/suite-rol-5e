// SPDX-License-Identifier: AGPL-3.0-or-later
import type { RouterHistory } from "@tanstack/react-router";
import { useSyncExternalStore } from "react";

/**
 * Where the current page is in the history of this browser tab (spec 011 FR-014): its index and the highest index
 * reached since the last push. The browser does not say whether a forward entry exists, so "Adelante" is enabled
 * only below the highest index. After a reload the highest index comes from `sessionStorage`; a stale value may
 * leave "Adelante" enabled without effect (plan §9).
 */
export interface HistoryPosition {
  index: number;
  highest: number;
}

const storageKey = "history-highest";
let position: HistoryPosition = { index: 0, highest: 0 };
const listeners = new Set<() => void>();
let untrack: (() => void) | undefined;

function indexOf(history: RouterHistory): number {
  const index = (history.location.state as { __TSR_index?: number }).__TSR_index;
  return typeof index === "number" ? index : 0;
}

function remember(highest: number) {
  try {
    sessionStorage.setItem(storageKey, String(highest));
  } catch {
    // Storage blocked: the position is then kept only until the page is reloaded.
  }
}

function restored(): number {
  try {
    const type = (
      performance.getEntriesByType("navigation")[0] as PerformanceNavigationTiming | undefined
    )?.type;
    if (type !== "reload" && type !== "back_forward") return 0;
    return Number(sessionStorage.getItem(storageKey)) || 0;
  } catch {
    return 0;
  }
}

function set(next: HistoryPosition) {
  if (next.index === position.index && next.highest === position.highest) return;
  position = next;
  remember(next.highest);
  listeners.forEach((listener) => listener());
}

/** Starts following the router's history; the router calls it once at creation. */
export function trackHistory(history: RouterHistory) {
  untrack?.();
  const index = indexOf(history);
  position = { index, highest: Math.max(index, restored()) };
  remember(position.highest);
  untrack = history.subscribe(({ action }) => {
    const current = indexOf(history);
    // A push drops the forward entries: nothing is ahead of the new page.
    const highest = action.type === "PUSH" ? current : Math.max(position.highest, current);
    set({ index: current, highest });
  });
}

export function useHistoryPosition(): HistoryPosition {
  return useSyncExternalStore(
    (listener) => {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    () => position,
  );
}
