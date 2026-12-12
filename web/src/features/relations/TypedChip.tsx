// SPDX-License-Identifier: AGPL-3.0-or-later
import { Badge } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { isTypedKind, type TypedKind, type TypedLink } from "./typedKinds";
import { chipText } from "./typedReading";

/** The icon of each kind, drawn inline because the app has no icon library (spec 010 FR-002). */
const ICONS: Record<TypedKind, string> = {
  MEMBER_OF: "M4 20c0-4 3-6 8-6s8 2 8 6M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8z",
  FREQUENTS: "M12 21s-7-6-7-11a7 7 0 0 1 14 0c0 5-7 11-7 11zM12 7a3 3 0 1 0 0 6 3 3 0 0 0 0-6z",
  KNOWS: "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z",
  OPERATES_IN: "M3 21V8l9-5 9 5v13M9 21v-6h6v6",
  INSIDE: "M3 3h18v18H3zM8 8h8v8H8z",
  ATTITUDE_TOWARDS: "M3 12h14M12 6l6 6-6 6",
  SPECIALIZES: "M12 3v6M12 9l-6 5v7M12 9l6 5v7",
  HOLDS: "M5 8h14v12H5zM9 8V5a3 3 0 0 1 6 0v3",
  LOCATED_IN: "M12 21l-8-9 8-9 8 9zM12 9v6",
  ROLE: "M12 3l2.6 5.6 6.1.7-4.5 4.2 1.2 6L12 16.5 6.6 19.5l1.2-6L3.3 9.3l6.1-.7z",
};

export function TypedIcon({ kind }: { kind: string }) {
  return (
    <svg
      width="12"
      height="12"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      data-testid="typed-chip-icon"
      data-kind={kind}
    >
      <path d={isTypedKind(kind) ? ICONS[kind] : "M5 12h14"} />
    </svg>
  );
}

/**
 * The chip of a typed link (spec 010 FR-002): filled, with the icon of its kind. `fromId` makes it read from
 * that end of the link.
 */
export function TypedChip({ link, fromId }: { link: TypedLink; fromId?: string }) {
  const { t } = useTranslation();
  return (
    <Badge
      size="sm"
      variant="filled"
      color="indigo"
      leftSection={<TypedIcon kind={link.kind} />}
      data-testid="typed-chip"
      data-kind={link.kind}
      style={{ textTransform: "none" }}
    >
      {chipText(t, link, fromId)}
    </Badge>
  );
}
