// SPDX-License-Identifier: AGPL-3.0-or-later
import { Autocomplete } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";

interface Props {
  campaignId: string;
  label: string;
  value: string;
  onChange: (value: string) => void;
  error?: string;
  required?: boolean;
}

/**
 * A label or an inverse label with the labels already used in the campaign as suggestions, each with the inverse
 * it was used with as a hint, "hermana de ↔ hermano de" (spec 009 FR-015). Choosing one fills only this field.
 * One line, at most 80 characters (FR-003).
 */
export function LabelInput({ campaignId, label, value, onChange, error, required }: Props) {
  const { t } = useTranslation();
  const suggestions = $api.useQuery("get", "/api/campaigns/{campaignId}/relation-labels", {
    params: { path: { campaignId }, query: { q: value.trim() } },
  });
  const paired = new Map<string, string>();
  for (const suggestion of suggestions.data ?? [])
    if (suggestion.pairedWith && !paired.has(suggestion.text))
      paired.set(suggestion.text, suggestion.pairedWith);
  const texts = [...new Set((suggestions.data ?? []).map((suggestion) => suggestion.text))];
  return (
    <Autocomplete
      label={label}
      data={texts}
      value={value}
      onChange={onChange}
      // The API already filtered by the typed text, ignoring case and accents.
      filter={({ options }) => options}
      renderOption={({ option }) => {
        const inverse = paired.get(option.value);
        return inverse
          ? t("relations.dialog.paired", { text: option.value, inverse })
          : option.value;
      }}
      maxLength={80}
      error={error}
      withAsterisk={required}
    />
  );
}
