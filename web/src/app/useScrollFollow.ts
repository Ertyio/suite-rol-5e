// SPDX-License-Identifier: AGPL-3.0-or-later
import { useRouter } from "@tanstack/react-router";
import { useEffect } from "react";

/** How long a restored position is pursued while the page draws its data (spec 011 plan §5). */
const FOLLOW_MS = 3000;
/** Entries whose position is kept; the oldest are dropped (spec 011 review F8). */
export const MAX_POSITIONS = 100;
/** A scroll this far from both the target and the last position set by the follower is the user's (a drag). */
const FAR_PX = 200;
const USER_EVENTS = ["wheel", "touchstart", "keydown", "mousedown"] as const;

/**
 * The router restores the scroll position of a page on back and forward as soon as it renders, but a sheet shows a
 * loading mark first, so the page is short and the position is cut. This keeps pursuing the saved position while the
 * page grows (up to a few seconds), and stops after that time or when the user acts (the browser's scroll anchoring can move the page when content above it changes size, so reaching the position is not the end) (spec 011 FR-015).
 */
export function useScrollFollow() {
  const router = useRouter();
  useEffect(() => {
    let stop: (() => void) | undefined;
    // The router's own cache is private: this keeps the position of every entry left, by its entry key.
    const positions = new Map<string, number>();
    const unsubscribeBefore = router.subscribe("onBeforeLoad", ({ fromLocation }) => {
      const key = fromLocation?.state.__TSR_key;
      if (!key) return;
      remember(positions, key, window.scrollY);
    });
    const unsubscribe = router.history.subscribe(({ action, location }) => {
      stop?.();
      stop = undefined;
      if (action.type !== "BACK" && action.type !== "FORWARD" && action.type !== "GO") return;
      const saved = positions.get(location.state.__TSR_key ?? "");
      if (saved && saved > 0) stop = follow(saved);
    });
    return () => {
      unsubscribeBefore();
      unsubscribe();
      stop?.();
    };
  }, [router]);
}

/** Stores a position keeping at most `MAX_POSITIONS` entries: the least recently stored are dropped. */
export function remember(positions: Map<string, number>, key: string, y: number) {
  positions.delete(key);
  positions.set(key, y);
  while (positions.size > MAX_POSITIONS) {
    positions.delete(positions.keys().next().value as string);
  }
}

export function follow(targetY: number): () => void {
  const observer = new ResizeObserver(apply);
  const timer = setTimeout(stop, FOLLOW_MS);
  let expectedY = window.scrollY;
  function apply() {
    if (Math.abs(window.scrollY - targetY) < 1) return;
    window.scrollTo({ top: targetY, behavior: "instant" });
    expectedY = window.scrollY;
  }
  function onScroll() {
    if (
      Math.abs(window.scrollY - targetY) > FAR_PX &&
      Math.abs(window.scrollY - expectedY) > FAR_PX
    ) {
      stop();
    }
  }
  function stop() {
    observer.disconnect();
    clearTimeout(timer);
    window.removeEventListener("scroll", onScroll);
    for (const name of USER_EVENTS) window.removeEventListener(name, stop);
  }
  for (const name of USER_EVENTS) window.addEventListener(name, stop, { passive: true });
  window.addEventListener("scroll", onScroll, { passive: true });
  observer.observe(document.documentElement);
  observer.observe(document.body);
  return stop;
}
