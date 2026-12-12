// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, MultiSelect, Stack, Text } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import type { EntityType } from "../entityTypes/types";

/** Lower case without accents: how the filter's search box compares, as the server does (FR-019). */
function fold(text: string): string {
  return text.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();
}

interface Props {
  campaignId: string;
  /** The entity type whose types or roles are offered. */
  type: EntityType;
  value: string[];
  onChange: (value: string[]) => void;
  size?: "xs" | "sm";
  /** What the values are; the search control omits it and reads it from the answer. */
  kind?: "TYPE" | "ROLE";
  /** Render nothing when the type has no values (the search control, FR-024). */
  hideWhenEmpty?: boolean;
}

/**
 * Filter by type or role (FR-019, FR-020): a searchable multi-select whose options read "<value> (<count>)".
 * One or more values are "any of". It is not remembered (FR-023): the owner of the state is the page.
 */
export function ClassificationFilter({
  campaignId,
  type,
  value,
  onChange,
  size = "xs",
  kind,
  hideWhenEmpty = false,
}: Props) {
  const { t } = useTranslation();
  const { data } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/classification-values",
    { params: { path: { campaignId }, query: { type } } },
    { refetchOnMount: "always" },
  );
  const values = Array.isArray(data?.values) ? data.values : [];
  if (hideWhenEmpty && values.length === 0) return null;
  const label = t((kind ?? data?.kind) === "ROLE" ? "filters.role" : "filters.type");
  const options = values.map((entry) => ({
    value: entry.value,
    label: `${entry.value} (${entry.count})`,
  }));
  // A chosen value that no longer exists stays visible, so it can be removed.
  for (const chosen of value)
    if (!options.some((option) => option.value === chosen))
      options.push({ value: chosen, label: chosen });
  return (
    <MultiSelect
      size={size}
      label={label}
      data={options}
      value={value}
      onChange={onChange}
      searchable
      clearable
      hidePickedOptions
      nothingFoundMessage={t("filters.nothingFound")}
      filter={({ options: all, search }) => {
        const wanted = fold(search.trim());
        return all.filter((option) => "label" in option && fold(option.label).includes(wanted));
      }}
      clearButtonProps={{ "aria-label": t("filters.clear", { name: label }) }}
    />
  );
}

/** "Nada con ese filtro." with the button that removes every filter of the list (FR-023). */
export function NothingWithFilter({ onClear }: { onClear: () => void }) {
  const { t } = useTranslation();
  return (
    <Stack gap="xs" data-testid="filter-empty">
      <Text>{t("filters.empty")}</Text>
      <Button size="xs" variant="default" onClick={onClear}>
        {t("filters.removeAll")}
      </Button>
    </Stack>
  );
}

/**
 * The `value` query parameter of a list or of the search. The contract types it as one string, but it is repeatable
 * (`value=a&value=b`, "any of"): the client writes an array that way. Nothing is sent when no value is chosen.
 */
export function valueParam(values: string[]): string | undefined {
  return values.length > 0 ? (values as unknown as string) : undefined;
}
