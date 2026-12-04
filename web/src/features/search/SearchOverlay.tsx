// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Group, Modal, Stack, Text, TextInput } from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { keepPreviousData } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState, type KeyboardEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { npcLabel } from "../npcs/npcLabel";

type Result = components["schemas"]["SearchResultDto"];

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
  const { data, isError, isFetching } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/search",
    { params: { path: { campaignId }, query: { q: debounced } } },
    { enabled: debounced !== "", placeholderData: keepPreviousData },
  );
  const results = debounced === "" ? [] : (data?.results ?? []);
  const current = Math.min(active, Math.max(results.length - 1, 0));

  const choose = (result: Result) => {
    onClose();
    if (result.type === "NPC") {
      void navigate({
        to: "/campaigns/$campaignId/npcs/{-$npcId}",
        params: { campaignId, npcId: result.id },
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
              <ResultRow result={result} />
            </li>
          ))}
        </ul>
      )}
    </Stack>
  );
}

function ResultRow({ result }: { result: Result }) {
  const { t } = useTranslation();
  const typeLabel = result.type === "NPC" ? t("search.types.npc") : t("search.types.location");
  const field = result.matchedField
    ? t(`search.fields.${result.matchedField}`, { defaultValue: result.matchedField })
    : null;
  return (
    <Stack gap={2}>
      <Group gap="xs" wrap="nowrap">
        <Badge size="sm" variant="light" color={result.type === "NPC" ? "blue" : "teal"}>
          {typeLabel}
        </Badge>
        <Text fw={500}>{npcLabel(result)}</Text>
        {result.approximate && (
          <Text size="xs" c="dimmed">
            {t("search.approximate")}
          </Text>
        )}
      </Group>
      {field && result.fragment && (
        <Text size="sm" c="dimmed" data-testid="search-fragment">
          {field}
          {": "}
          {result.fragment.map((part, index) =>
            part.highlighted ? <mark key={index}>{part.text}</mark> : part.text,
          )}
        </Text>
      )}
    </Stack>
  );
}
