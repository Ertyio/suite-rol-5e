// SPDX-License-Identifier: AGPL-3.0-or-later
import { Tooltip, UnstyledButton } from "@mantine/core";
import { useTranslation } from "react-i18next";

/** The kind of link a group holds (spec 011 FR-001, FR-002). */
export type GroupKind = "world" | "free" | "reference";

/** Inline icons, as the app has no icon library (spec 010 FR-002). */
const PATHS: Record<GroupKind, string> = {
  // a globe: a link of the world (membership, place, attitude)
  world: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18",
  // two ends joined by a free line
  free: "M5 12a2 2 0 1 0 0 .01M19 12a2 2 0 1 0 0 .01M7 12h10",
  // a document
  reference: "M7 3h7l4 4v14H7zM14 3v4h4M10 12h5M10 16h5",
};

interface Props {
  kind: GroupKind;
  /** Reachable with the keyboard so the tooltip shows on focus (not inside another button, like a tab). */
  focusable?: boolean;
  /** Forces the tooltip open (for instance while the tab that holds the icon has the keyboard focus). */
  tooltipOpened?: boolean;
}

/** A small icon with the name of the kind as tooltip and accessible name: the kind of link of a group (FR-002). */
export function KindIcon({ kind, focusable = true, tooltipOpened }: Props) {
  const { t } = useTranslation();
  const name = t(`groups.kinds.${kind}`);
  const svg = (
    <svg
      width="14"
      height="14"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d={PATHS[kind]} />
    </svg>
  );
  const style = {
    display: "inline-flex",
    alignItems: "center",
    color: "var(--mantine-color-dimmed)",
  } as const;
  return (
    <Tooltip
      label={name}
      withArrow
      openDelay={150}
      opened={tooltipOpened}
      events={{ hover: true, focus: true, touch: false }}
    >
      {focusable ? (
        <UnstyledButton
          type="button"
          aria-label={name}
          data-testid="kind-icon"
          data-kind={kind}
          style={style}
        >
          {svg}
        </UnstyledButton>
      ) : (
        <span role="img" aria-label={name} data-testid="kind-icon" data-kind={kind} style={style}>
          {svg}
        </span>
      )}
    </Tooltip>
  );
}
