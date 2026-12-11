// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Button, Group, Modal, Stack, Text, TextInput } from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { keepPreviousData } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState, type KeyboardEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { InactiveMark } from "../../components/InactiveMark";
import { InformationMarks } from "../../components/InformationMarks";
import { LockIcon, SECRET_STYLE } from "../../components/SecretPart";
import { refLabel } from "../../components/EntitySelect";
import { npcLabel } from "../npcs/npcLabel";
import { TypedChip } from "../relations/TypedChip";

type Result = components["schemas"]["SearchResultDto"];

/** Type filters of FR-021: `null` is "Todos"; the others are the API's `type` values. */
const TYPE_FILTERS = [
  { type: null, label: "search.filter.all" },
  { type: "NPC", label: "search.types.npc" },
  { type: "PC", label: "search.types.pc" },
  { type: "LOCATION", label: "search.types.location" },
  { type: "ORGANIZATION", label: "search.types.organization" },
  { type: "CHARACTER_CLASS", label: "search.types.character_class" },
  { type: "WORLD_CONCEPT", label: "search.types.world_concept" },
  { type: "INFORMATION", label: "search.types.information" },
  { type: "RELATION", label: "search.types.relation" },
] as const;

const TYPE_BADGES: Record<string, { label: string; color: string }> = {
  NPC: { label: "search.types.npc", color: "blue" },
  PC: { label: "search.types.pc", color: "grape" },
  LOCATION: { label: "search.types.location", color: "teal" },
  ORGANIZATION: { label: "search.types.organization", color: "orange" },
  CHARACTER_CLASS: { label: "search.types.character_class", color: "indigo" },
  WORLD_CONCEPT: { label: "search.types.world_concept", color: "lime" },
  INFORMATION: { label: "search.types.information", color: "cyan" },
};

type Props = { campaignId: string; opened: boolean; onClose: () => void };

/** Search overlay (FR-024, FR-025, NFR-006): type to see matches, arrows + Enter to open a sheet. */
export function SearchOverlay({ campaignId, opened, onClose }: Props) {
  const { t } = useTranslation();
  return (
    <Modal opened={opened} onClose={onClose} title={t("search.title")} size="lg">
      <SearchBody campaignId={campaignId} onClose={onClose} />
    </Modal>
  );
}

function SearchBody({ campaignId, onClose }: { campaignId: string; onClose: () => void }) {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [text, setText] = useState("");
  const [debounced] = useDebouncedValue(text.trim(), 150);
  const [active, setActive] = useState(0);
  // Lives as long as the overlay is open: the overlay body unmounts on close, so it is not remembered (FR-021).
  const [typeFilter, setTypeFilter] = useState<string | null>(null);
  const pcs = $api.useQuery("get", "/api/campaigns/{campaignId}/player-characters", {
    params: { path: { campaignId } },
  });
  const inactivePcs = new Set((pcs.data ?? []).filter((pc) => !pc.active).map((pc) => pc.id));
  const { data, isError, isFetching } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/search",
    { params: { path: { campaignId }, query: { q: debounced, type: typeFilter ?? undefined } } },
    { enabled: debounced !== "", placeholderData: keepPreviousData },
  );
  const results = debounced === "" ? [] : (data?.results ?? []);
  const current = Math.min(active, Math.max(results.length - 1, 0));

  const choose = (result: Result) => {
    onClose();
    if (result.type === "RELATION") {
      // The section filtered by both ends, the first one being the end the relation was read from (spec 010 FR-011).
      if (result.relation)
        void navigate({
          to: "/campaigns/$campaignId/relations",
          params: { campaignId },
          search: { entity: result.relation.from.id, other: result.relation.to.id },
        });
    } else if (result.type === "NPC") {
      void navigate({
        to: "/campaigns/$campaignId/npcs/{-$npcId}",
        params: { campaignId, npcId: result.id },
      });
    } else if (result.type === "PC") {
      void navigate({
        to: "/campaigns/$campaignId/player-characters/{-$pcId}",
        params: { campaignId, pcId: result.id },
      });
    } else if (result.type === "INFORMATION") {
      void navigate({
        to: "/campaigns/$campaignId/information/{-$infoId}",
        params: { campaignId, infoId: result.id },
      });
    } else if (result.type === "ORGANIZATION") {
      void navigate({
        to: "/campaigns/$campaignId/organizations/{-$organizationId}",
        params: { campaignId, organizationId: result.id },
      });
    } else if (result.type === "CHARACTER_CLASS") {
      void navigate({
        to: "/campaigns/$campaignId/character-classes/{-$classId}",
        params: { campaignId, classId: result.id },
      });
    } else if (result.type === "WORLD_CONCEPT") {
      void navigate({
        to: "/campaigns/$campaignId/concepts/{-$conceptId}",
        params: { campaignId, conceptId: result.id },
      });
    } else {
      void navigate({
        to: "/campaigns/$campaignId/locations/{-$locationId}",
        params: { campaignId, locationId: result.id },
      });
    }
  };

  const onKeyDown = (event: KeyboardEvent) => {
    if (results.length === 0) return;
    if (event.key === "ArrowDown") {
      event.preventDefault();
      setActive((index) => (Math.min(index, results.length - 1) + 1) % results.length);
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      setActive(
        (index) => (Math.min(index, results.length - 1) - 1 + results.length) % results.length,
      );
    } else if (event.key === "Enter") {
      event.preventDefault();
      const result = results[current];
      if (result) choose(result);
    }
  };

  return (
    <Stack gap="sm">
      <TextInput
        data-autofocus
        aria-label={t("search.input")}
        placeholder={t("shell.searchPlaceholder")}
        role="combobox"
        aria-expanded={results.length > 0}
        aria-controls="search-results"
        aria-activedescendant={results.length > 0 ? `search-result-${current}` : undefined}
        value={text}
        onChange={(event) => {
          setText(event.currentTarget.value);
          setActive(0);
        }}
        onKeyDown={onKeyDown}
      />
      <Group gap="xs" role="group" aria-label={t("search.filter.label")}>
        {TYPE_FILTERS.map((filter) => (
          <Button
            key={filter.label}
            size="compact-sm"
            variant={typeFilter === filter.type ? "filled" : "default"}
            aria-pressed={typeFilter === filter.type}
            onClick={() => {
              setTypeFilter(filter.type);
              setActive(0);
            }}
          >
            {t(filter.label)}
          </Button>
        ))}
      </Group>
      {isError && <Alert color="red">{t("search.error")}</Alert>}
      {debounced !== "" && !isError && !isFetching && results.length === 0 && (
        <Text data-testid="search-empty">{t("search.empty")}</Text>
      )}
      {results.length > 0 && (
        <ul
          id="search-results"
          role="listbox"
          aria-label={t("search.results")}
          style={{ listStyle: "none", margin: 0, padding: 0 }}
        >
          {results.map((result, index) => (
            <li
              key={`${result.type}-${result.id}`}
              id={`search-result-${index}`}
              role="option"
              aria-selected={index === current}
              data-testid="search-result"
              onClick={() => choose(result)}
              onKeyDown={(event) => event.key === "Enter" && choose(result)}
              onMouseMove={() => setActive(index)}
              style={{
                cursor: "pointer",
                padding: "6px 8px",
                borderRadius: 4,
                background: index === current ? "var(--mantine-color-gray-1)" : undefined,
              }}
            >
              <ResultRow
                result={result}
                inactive={result.type === "PC" && inactivePcs.has(result.id)}
              />
            </li>
          ))}
        </ul>
      )}
    </Stack>
  );
}

/** A relation found by its texts (spec 010 FR-011): badge, header as read from `from`, typed chips and marks. */
function RelationResultRow({ result }: { result: Result }) {
  const { t } = useTranslation();
  const relation = result.relation;
  if (!relation) return null;
  const label = relation.label;
  const fragment = result.fragment ?? [];
  // The fragment is the matched reading, highlighted: it replaces the label when it is the same text.
  const labelParts =
    fragment.map((part) => part.text).join("") === label
      ? fragment
      : [{ text: label, highlighted: false }];
  return (
    <Group gap="xs" wrap="wrap">
      <Badge size="sm" variant="light" color="gray">
        {t("search.badges.relation")}
      </Badge>
      <Text
        fw={500}
        data-testid="relation-result-title"
        data-title={`${refLabel(relation.from)} — ${label} → ${refLabel(relation.to)}`}
      >
        {refLabel(relation.from)} {"— "}
        {labelParts.map((part, index) =>
          part.highlighted ? <mark key={index}>{part.text}</mark> : part.text,
        )}{" "}
        {"→ "}
        {refLabel(relation.to)}
      </Text>
      {relation.typed.map((link) => (
        <TypedChip key={link.key} link={link} fromId={relation.from.id} />
      ))}
      {result.draft && (
        <Badge size="sm" variant="light" color="yellow">
          {t("relations.row.marks.draft")}
        </Badge>
      )}
    </Group>
  );
}

function ResultRow({ result, inactive }: { result: Result; inactive: boolean }) {
  const { t } = useTranslation();
  if (result.type === "RELATION") return <RelationResultRow result={result} />;
  const badge = TYPE_BADGES[result.type] ?? TYPE_BADGES.LOCATION!;
  const field = result.matchedField
    ? t(`search.fields.${result.matchedField}`, { defaultValue: result.matchedField })
    : null;
  const secret = result.matchedField === "secret";
  return (
    <Stack gap={2}>
      <Group gap="xs" wrap="nowrap">
        <Badge size="sm" variant="light" color={badge.color}>
          {t(badge.label)}
        </Badge>
        <Text fw={500}>{npcLabel(result)}</Text>
        {inactive && <InactiveMark />}
        <InformationMarks draft={result.draft} rumor={result.rumor} />
        {result.approximate && (
          <Text size="xs" c="dimmed">
            {t("search.approximate")}
          </Text>
        )}
      </Group>
      {field && result.fragment && (
        <Text
          size="sm"
          c="dimmed"
          data-testid="search-fragment"
          style={secret ? { ...SECRET_STYLE, padding: "2px 6px" } : undefined}
        >
          {secret && <LockIcon />} {field}
          {": "}
          {result.fragment.map((part, index) =>
            part.highlighted ? <mark key={index}>{part.text}</mark> : part.text,
          )}
        </Text>
      )}
    </Stack>
  );
}
