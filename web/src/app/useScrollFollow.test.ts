// SPDX-License-Identifier: AGPL-3.0-or-later
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { follow, MAX_POSITIONS, remember } from "./useScrollFollow";

describe("remember (spec 011 review F8)", () => {
  it("keeps at most the bounded number of positions, dropping the oldest", () => {
    const positions = new Map<string, number>();
    for (let index = 0; index < MAX_POSITIONS + 5; index++) remember(positions, `k${index}`, index);
    expect(positions.size).toBe(MAX_POSITIONS);
    expect(positions.has("k0")).toBe(false);
    expect(positions.get(`k${MAX_POSITIONS + 4}`)).toBe(MAX_POSITIONS + 4);
  });
});

describe("follow", () => {
  let scrollY = 0;
  let resize: () => void = () => {};
  const scrollTo = vi.fn((options: ScrollToOptions) => {
    scrollY = options.top ?? 0;
  });

  beforeEach(() => {
    scrollY = 0;
    scrollTo.mockClear();
    vi.stubGlobal(
      "ResizeObserver",
      class {
        constructor(callback: () => void) {
          resize = callback;
        }
        observe() {}
        disconnect() {
          resize = () => {};
        }
      },
    );
    Object.defineProperty(window, "scrollY", { configurable: true, get: () => scrollY });
    window.scrollTo = scrollTo as unknown as typeof window.scrollTo;
  });
  afterEach(() => vi.unstubAllGlobals());

  it("pursues the target while the page grows and stops when the user scrolls far from it", () => {
    const stop = follow(1000);
    resize();
    expect(scrollTo).toHaveBeenCalledTimes(1);

    scrollY = 20; // the user drags the scrollbar far from the target
    window.dispatchEvent(new Event("scroll"));
    resize();
    expect(scrollTo).toHaveBeenCalledTimes(1);
    stop();
  });

  it("keeps following when the page is still short (the browser clamps its own scroll)", () => {
    const stop = follow(1000);
    scrollTo.mockImplementationOnce(() => {
      scrollY = 300; // clamped: the page is only that long
    });
    resize();
    window.dispatchEvent(new Event("scroll"));
    resize();
    expect(scrollTo).toHaveBeenCalledTimes(2);
    stop();
  });
});
