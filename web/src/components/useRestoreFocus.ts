// SPDX-License-Identifier: AGPL-3.0-or-later
import { useEffect, useState } from "react";

/**
 * Gives the focus back to what had it when a dialog that mounts already open goes away (Mantine returns the focus only
 * for a dialog that is opened after it mounted): "Editar" is focused again after Escape (spec 016 NFR-005).
 */
export function useRestoreFocus() {
  // Read while rendering, before the dialog moves the focus into itself.
  const [trigger] = useState(() => document.activeElement);
  useEffect(
    () => () => {
      window.setTimeout(() => {
        const active = document.activeElement;
        if (
          trigger instanceof HTMLElement &&
          trigger.isConnected &&
          (!active || active === document.body)
        )
          trigger.focus();
      }, 0);
    },
    [trigger],
  );
}
