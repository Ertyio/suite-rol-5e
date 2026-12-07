// SPDX-License-Identifier: AGPL-3.0-or-later
import { TagsInput } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { textKey } from "./relationText";

interface Props {
  campaignId: string;
  value: string[];
  onChange: (value: string[]) => void;
}

/**
 * The categories of a relation: the twelve suggested ones, then the campaign's, and any typed text (spec 009
 * FR-016). A typed category equal to a suggestion or to a chip, ignoring case and accents, uses that spelling.
 */
export function CategoriesInput({ campaignId, value, onChange }: Props) {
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
      data={known}
      value={value}
      onChange={change}
      clearable={false}
    />
  );
}
