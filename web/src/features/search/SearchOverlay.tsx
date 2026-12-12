// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Alert,
  Badge,
  Button,
  Group,
  Modal,
  Stack,
  Text,
  TextInput,
  VisuallyHidden,
} from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { keepPreviousData } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState, type KeyboardEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { ClassificationFilter, valueParam } from "../../components/ClassificationFilter";
import { InactiveMark } from "../../components/InactiveMark";
import { InformationMarks } from "../../components/InformationMarks";
import { LockIcon, SECRET_STYLE } from "../../components/SecretPart";
import { refLabel } from "../../components/EntitySelect";
import { entityTypes } from "../../entityTypes";
import type { EntityType } from "../../entityTypes/types";
import { filterTypes } from "../../entityTypes/orders";
import { npcLabel } from "../npcs/npcLabel";
import { TypedChip } from "../relations/TypedChip";

type Result = components["schemas"]["SearchResultDto"];

/** Type filters of FR-021: "Todos" (`null`), the entity types in their filter order, then relations. */
function typeFilters(): { type: string | null; label: string }[] {
  return [
    { type: null, label: "search.filter.all" },
    ...filterTypes().map((type) => ({ type, label: entityTypes[type].labels.filter })),
    { type: "RELATION", label: "search.types.relation" },
  ];
}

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
  // The values of the second control (FR-024): only for one entity type that has types or roles.
  const [classification, setClassification] = useState<string[]>([]);
  const classified =
    typeFilter !== null &&
    typeFilter !== "RELATION" &&
    entityTypes[typeFilter as EntityType]?.classified === true;
  const pcs = $api.useQuery("get", "/api/campaigns/{campaignId}/player-characters", {
    params: { path: { campaignId } },
  });
  const inactivePcs = new Set((pcs.data ?? []).filter((pc) => !pc.active).map((pc) => pc.id));
  const { data, isError, isFetching } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/search",
    {
      params: {
        path: { campaignId },
        query: {
          q: debounced,
          type: typeFilter ?? undefined,
          value: classified ? valueParam(classification) : undefined,
        },
      },
    },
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
    } else {
      void navigate(entityTypes[result.type].sheet(campaignId, result.id) as never);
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
        {typeFilters().map((filter) => (
          <Button
            key={filter.label}
            size="compact-sm"
            variant={typeFilter === filter.type ? "filled" : "default"}
            aria-pressed={typeFilter === filter.type}
            onClick={() => {
              setTypeFilter(filter.type);
              setClassification([]);
              setActive(0);
            }}
          >
            {t(filter.label)}
          </Button>
        ))}
      </Group>
      {classified && (
        <ClassificationFilter
          key={typeFilter}
          campaignId={campaignId}
          type={typeFilter as EntityType}
          value={classification}
          onChange={(next) => {
            setClassification(next);
            setActive(0);
          }}
          size="sm"
          hideWhenEmpty
        />
      )}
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
  const badge = entityTypes[result.type];
  const field = result.matchedField
    ? t(`search.fields.${result.matchedField}`, { defaultValue: result.matchedField })
    : null;
  const secret = result.matchedField === "secret";
  return (
    <Stack gap={2}>
      <Group gap="xs" wrap="nowrap">
        <Badge size="sm" variant="light" color={badge.color}>
          {t(badge.labels.name)}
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
      {result.alias && (
        <Text
          size="sm"
          c="dimmed"
          data-testid="search-alias"
          style={secret ? { ...SECRET_STYLE, padding: "2px 6px" } : undefined}
        >
          {secret && <LockIcon />}{" "}
          {secret && <VisuallyHidden>{t("search.secretAlias")}</VisuallyHidden>}
          {t("search.alias", { alias: result.alias })}
        </Text>
      )}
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
