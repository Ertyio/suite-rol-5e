// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, TagsInput } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { textKey } from "./relationText";
import { TypedIcon } from "./TypedChip";
import type { TypedKind } from "./typedKinds";

/** A basic category: a typed kind, named with its reading from "Desde", marked or not (spec 010 FR-007). */
export interface BasicCategory {
  key: string;
  kind: TypedKind;
  text: string;
  marked: boolean;
}

interface Props {
  campaignId: string;
  value: string[];
  onChange: (value: string[]) => void;
  /** The basic categories that go first, in the style of the typed chips. */
  basic?: BasicCategory[];
  onToggleBasic?: (key: string) => void;
}

/**
 * The categories of a relation: the twelve suggested ones, then the campaign's, and any typed text (spec 009
 * FR-016). A typed category equal to a suggestion or to a chip, ignoring case and accents, uses that spelling.
 */
export function CategoriesInput({ campaignId, value, onChange, basic = [], onToggleBasic }: Props) {
  const { t } = useTranslation();
  const suggestions = $api.useQuery("get", "/api/campaigns/{campaignId}/relation-categories", {
    params: { path: { campaignId } },
  });
  const known = suggestions.data ?? [];

  function change(next: string[]) {
    const kept: string[] = [];
    for (const raw of next) {
      const text = raw.trim();
      if (text === "") continue;
      const existing = [...kept, ...value, ...known].find(
        (item) => textKey(item) === textKey(text),
      );
      const chosen = existing ?? text;
      if (!kept.some((item) => textKey(item) === textKey(chosen))) kept.push(chosen);
    }
    onChange(kept);
  }

  return (
    <TagsInput
      label={t("relations.dialog.categories")}
      placeholder={t("relations.dialog.categoriesPlaceholder")}
      description={
        basic.length > 0 ? (
          <Group gap={6} component="span" data-testid="basic-categories">
            {basic.map((category) => (
              <Button
                key={category.key}
                size="compact-xs"
                radius="xl"
                color="indigo"
                variant={category.marked ? "filled" : "outline"}
                aria-pressed={category.marked}
                leftSection={<TypedIcon kind={category.kind} />}
                data-testid="basic-category"
                data-kind={category.kind}
                onClick={() => onToggleBasic?.(category.key)}
                style={{ textTransform: "none" }}
              >
                {category.text}
              </Button>
            ))}
          </Group>
        ) : undefined
      }
      inputWrapperOrder={["label", "description", "input", "error"]}
      data={known}
      value={value}
      onChange={change}
      clearable={false}
    />
  );
}
