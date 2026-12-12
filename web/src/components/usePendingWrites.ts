// SPDX-License-Identifier: AGPL-3.0-or-later
import { useCallback, useRef } from "react";

/**
 * Keeps the last write a sheet's block started, whatever dialog it came from: a dialog closed before its save ends
 * still lets the block know when the save is over, so the next one reads what was saved (never a read that may
 * predate the pending write).
 */
export function usePendingWrites() {
  const last = useRef<Promise<unknown>>(Promise.resolve());
  const run = useCallback(<T>(action: () => Promise<T>): Promise<T> => {
    const started = action();
    last.current = started.catch(() => undefined);
    return started;
  }, []);
  const settled = useCallback(() => last.current, []);
  return { run, settled };
}
