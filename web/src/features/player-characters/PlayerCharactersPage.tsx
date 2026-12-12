// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, NavLink, Stack, Text, Title } from "@mantine/core";
import { Link, useNavigate, useParams, useSearch } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import {
  ClassificationFilter,
  NothingWithFilter,
  valueParam,
} from "../../components/ClassificationFilter";
import type { components } from "../../api/schema";
import { refLabel } from "../../components/EntitySelect";
import { Portrait } from "../../components/Portrait";
import { PcCreateModal } from "./PcCreateModal";
import { UI_KEY, useEntryKey } from "../../app/useEntryState";
import { PcSheet } from "./PcSheet";
import { parsePcSearch, type PcTab } from "./pcSearch";

type Pc = components["schemas"]["PlayerCharacterRefDto"];

/**
 * PJs section: the active PCs first and a folded "Inactivos" group (FR-002), with the selected sheet next to it.
 * The API lists the PCs alphabetically, active and inactive mixed; the page groups them.
 */
export function PlayerCharactersPage() {
  const { t } = useTranslation();
  const { campaignId = "", pcId } = useParams({ strict: false });
  const navigate = useNavigate();
  const { tab } = parsePcSearch(useSearch({ strict: false }) as Record<string, unknown>);
  const entryKey = useEntryKey();
  // The filter is not remembered: it restarts when the section is left (FR-023).
  const [values, setValues] = useState<string[]>([]);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters",
    { params: { path: { campaignId }, query: { value: valueParam(values) } } },
  );
  const [creating, setCreating] = useState(false);
  const [inactiveOpen, setInactiveOpen] = useState(false);
  // The sheet opens on "Ficha" only right after creating the PC (FR-025).
  const [justCreated, setJustCreated] = useState<string | null>(null);
  const [seenPcId, setSeenPcId] = useState(pcId);
  if (pcId !== seenPcId) {
    setSeenPcId(pcId);
    if (pcId !== justCreated) setJustCreated(null);
  }

  const openPc = (id: string) =>
    void navigate({
      to: "/campaigns/$campaignId/player-characters/{-$pcId}",
      params: { campaignId, pcId: id },
    });

  // A tab change replaces the entry (no history step of its own) and keeps the entry's UI state (FR-013, FR-015).
  const changeTab = (next: PcTab) =>
    void navigate({
      to: "/campaigns/$campaignId/player-characters/{-$pcId}",
      params: { campaignId, pcId },
      search: { tab: next },
      replace: true,
      resetScroll: false,
      state: (previous) => ({ ...previous, [UI_KEY]: entryKey }),
    });

  const active = (data ?? []).filter((pc) => pc.active);
  const inactive = (data ?? []).filter((pc) => !pc.active);
  // Unfold the group when the open PC is in it, so the selection is never hidden.
  const inactiveShown = inactiveOpen || inactive.some((pc) => pc.id === pcId);

  const row = (pc: Pc) => (
    <li key={pc.id}>
      <NavLink
        label={
          <Group gap="xs" wrap="nowrap">
            <Portrait campaignId={campaignId} imageId={pc.portraitImageId} size={28} />
            <Stack gap={0}>
              <span>{refLabel(pc)}</span>
              {pc.player && (
                <Text size="xs" c="dimmed" data-testid="pc-player">
                  {pc.player}
                </Text>
              )}
            </Stack>
          </Group>
        }
        active={pc.id === pcId}
        aria-current={pc.id === pcId ? "page" : undefined}
        renderRoot={(props) => (
          <Link
            {...props}
            to="/campaigns/$campaignId/player-characters/{-$pcId}"
            params={{ campaignId, pcId: pc.id }}
          />
        )}
      />
    </li>
  );

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-pcs">
      <Stack w={260} miw={220} gap="sm" component="section" aria-label={t("pcs.list.label")}>
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("pcs.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("pcs.create.open")}
          </Button>
        </Group>
        <ClassificationFilter
          campaignId={campaignId}
          type="PC"
          kind="ROLE"
          value={values}
          onChange={setValues}
        />
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("pcs.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("pcs.list.error")}</Alert>}
        {data &&
          data.length === 0 &&
          (values.length > 0 ? (
            <NothingWithFilter onClear={() => setValues([])} />
          ) : (
            <Text>{t("pcs.list.empty")}</Text>
          ))}
        {data && active.length > 0 && (
          <ul
            style={{ listStyle: "none", margin: 0, padding: 0 }}
            data-testid="pc-list-active"
            aria-label={t("pcs.list.active")}
          >
            {active.map(row)}
          </ul>
        )}
        {inactive.length > 0 && (
          <Stack gap={4} component="section" data-testid="pc-inactive-group">
            <Button
              variant="subtle"
              size="compact-sm"
              justify="flex-start"
              aria-expanded={inactiveShown}
              aria-controls="pc-list-inactive"
              onClick={() => setInactiveOpen(!inactiveShown)}
            >
              {`${inactiveShown ? "▾" : "▸"} ${t("pcs.list.inactive")} (${inactive.length})`}
            </Button>
            <div id="pc-list-inactive">
              {inactiveShown && (
                <ul style={{ listStyle: "none", margin: 0, padding: 0 }}>{inactive.map(row)}</ul>
              )}
            </div>
          </Stack>
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {pcId ? (
          <PcSheet
            key={pcId}
            campaignId={campaignId}
            pcId={pcId}
            openOnSheet={justCreated === pcId}
            tab={tab}
            onTab={changeTab}
            onOpenPc={openPc}
          />
        ) : (
          <Text c="dimmed">{t("pcs.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <PcCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onOpenPc={(id, created) => {
            setCreating(false);
            if (created) setJustCreated(id);
            openPc(id);
          }}
        />
      )}
    </Group>
  );
}
