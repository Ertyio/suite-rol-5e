// SPDX-License-Identifier: AGPL-3.0-or-later
import { Box } from "@mantine/core";

/** Empty slot where the portrait will go (portraits are out of scope of spec 005). */
export function PortraitSlot({ size = 28 }: { size?: number }) {
  return (
    <Box
      aria-hidden="true"
      data-testid="portrait-slot"
      w={size}
      h={size}
      style={{
        flex: "none",
        borderRadius: 4,
        border: "1px dashed var(--mantine-color-gray-5)",
        background: "var(--mantine-color-gray-0)",
      }}
    />
  );
}
