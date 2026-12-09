// SPDX-License-Identifier: AGPL-3.0-or-later
import { List, Text } from "@mantine/core";
import { useTranslation } from "react-i18next";
import type { PackageIssue } from "./usePortability";

/**
 * The errors or the warnings of a package, one per item as `<file>, línea <n>: <message>` (without a line,
 * `<file>: <message>`). [kind] names the list, so that a warning is never read as an error (spec 013 FR-016).
 */
export function IssueList({
  issues,
  kind,
  testId,
}: {
  issues: PackageIssue[];
  kind: "errors" | "warnings";
  testId: string;
}) {
  const { t } = useTranslation();
  return (
    <List
      spacing={4}
      size="sm"
      data-testid={testId}
      // A long list scrolls inside its dialog; it takes a Tab stop so the keyboard can scroll it (NFR-006).
      style={{ maxHeight: 240, overflowY: "auto" }}
      tabIndex={0}
      aria-label={t(`portability.${kind}`)}
    >
      {issues.map((issue, index) => (
        <List.Item key={index}>
          <Text size="sm" component="span">
            {issue.line == null
              ? t("portability.issue.noLine", { file: issue.file, message: issue.message })
              : t("portability.issue.line", {
                  file: issue.file,
                  line: issue.line,
                  message: issue.message,
                })}
          </Text>
        </List.Item>
      ))}
    </List>
  );
}
