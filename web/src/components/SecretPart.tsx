// SPDX-License-Identifier: AGPL-3.0-or-later
import { Box, Group, Text, UnstyledButton } from "@mantine/core";
import { useId, useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";

/** Style shared by the secret block and the secret fragments of the search (FR-018, FR-020). */
export const SECRET_STYLE = {
  background: "var(--mantine-color-grape-0)",
  border: "1px solid var(--mantine-color-grape-4)",
  borderRadius: 4,
} as const;

/** A small padlock; drawn inline because the app has no icon library. */
export function LockIcon() {
  return (
    <svg
      width="16"
      height="16"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      aria-hidden="true"
      data-testid="lock-icon"
    >
      <rect x="5" y="11" width="14" height="10" rx="2" />
      <path d="M8 11V7a4 4 0 0 1 8 0v4" />
    </svg>
  );
}

/**
 * The "Parte secreta" block of a sheet (FR-018): own background and border, a padlock, folded every time the sheet
 * is opened and unfolded only with an explicit action. It never says who knows it. The content (the editable text)
 * is only rendered while unfolded.
 */
export function SecretPart({ children }: { children: ReactNode }) {
  const { t } = useTranslation();
  const [open, setOpen] = useState(false);
  const bodyId = useId();
  return (
    <Box component="section" p="sm" style={SECRET_STYLE} data-testid="secret-part">
      <UnstyledButton
        onClick={() => setOpen((value) => !value)}
        aria-expanded={open}
        aria-controls={bodyId}
        w="100%"
      >
        <Group gap="xs">
          <LockIcon />
          <Text fw={600}>{t("secret.title")}</Text>
          <Text size="sm" c="dimmed">
            {open ? t("secret.fold") : t("secret.unfold")}
          </Text>
        </Group>
      </UnstyledButton>
      <div id={bodyId}>{open && <Box mt="xs">{children}</Box>}</div>
    </Box>
  );
}
