// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, SegmentedControl, Stack, Text, Title } from "@mantine/core";
import { Link, useNavigate, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { EntitySelect } from "../../components/EntitySelect";
import { InformationCreateModal } from "../../components/InformationCreateModal";
import { InformationMarks } from "../../components/InformationMarks";
import { entityTypes } from "../../entityTypes";
import { InformationSheet } from "./InformationSheet";

interface Filters {
  canon: "all" | "CANON" | "DRAFT";
  rumor: "all" | "true" | "false";
  linked: "all" | "true" | "false";
  entityId: string | null;
}

const NO_FILTERS: Filters = { canon: "all", rumor: "all", linked: "all", entityId: null };

/**
 * Information section (FR-012, FR-013): every item of the campaign, newest change first, with four filters that
 * combine and are not remembered, and the selected item's sheet in the side panel.
 */
export function InformationPage() {
  const { t } = useTranslation();
  const { campaignId = "", infoId } = useParams({ strict: false });
  const navigate = useNavigate();
  const [filters, setFilters] = useState<Filters>(NO_FILTERS);
  const [creating, setCreating] = useState(false);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/information",
    {
      params: {
        path: { campaignId },
        query: {
          ...(filters.canon !== "all" ? { canon: filters.canon } : {}),
          ...(filters.rumor !== "all" ? { rumor: filters.rumor } : {}),
          ...(filters.linked !== "all" ? { linked: filters.linked } : {}),
          ...(filters.entityId ? { entityId: filters.entityId } : {}),
        },
      },
    },
  );
  const filtered = JSON.stringify(filters) !== JSON.stringify(NO_FILTERS);

  const open = (id: string | undefined) =>
    void navigate({
      to: "/campaigns/$campaignId/information/{-$infoId}",
      params: { campaignId, infoId: id },
    });

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-information">
      <Stack
        w={340}
        miw={260}
        gap="sm"
        component="section"
        aria-label={t("information.list.label")}
      >
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("information.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("information.create.open")}
          </Button>
        </Group>
        <Stack gap="xs" role="group" aria-label={t("information.filters.label")}>
          <SegmentedControl
            size="xs"
            fullWidth
            aria-label={t("information.filters.canon.label")}
            value={filters.canon}
            onChange={(value) => setFilters({ ...filters, canon: value as Filters["canon"] })}
            data={[
              { value: "all", label: t("information.filters.canon.all") },
              { value: "CANON", label: t("information.filters.canon.canon") },
              { value: "DRAFT", label: t("information.filters.canon.draft") },
            ]}
          />
          <SegmentedControl
            size="xs"
            fullWidth
            aria-label={t("information.filters.rumor.label")}
            value={filters.rumor}
            onChange={(value) => setFilters({ ...filters, rumor: value as Filters["rumor"] })}
            data={[
              { value: "all", label: t("information.filters.rumor.all") },
              { value: "true", label: t("information.filters.rumor.only") },
              { value: "false", label: t("information.filters.rumor.none") },
            ]}
          />
          <SegmentedControl
            size="xs"
            fullWidth
            aria-label={t("information.filters.linked.label")}
            value={filters.linked}
            // Spec 007 FR-008: while an entity is chosen only linked items are listed, so the filter is fixed.
            disabled={filters.entityId !== null}
            onChange={(value) => setFilters({ ...filters, linked: value as Filters["linked"] })}
            data={[
              { value: "all", label: t("information.filters.linked.all") },
              { value: "true", label: t("information.filters.linked.linked") },
              { value: "false", label: t("information.filters.linked.unlinked") },
            ]}
          />
          <EntitySelect
            campaignId={campaignId}
            kind="entity"
            label={t("information.filters.entity")}
            value={filters.entityId}
            onChange={(entityId) =>
              setFilters({ ...filters, entityId, linked: entityId ? "true" : filters.linked })
            }
            clearable
          />
        </Stack>
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("information.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("information.list.error")}</Alert>}
        {data && data.length === 0 && !filtered && (
          <Text data-testid="information-empty">{t("information.list.empty")}</Text>
        )}
        {data && data.length === 0 && filtered && (
          <Stack gap="xs" align="flex-start" data-testid="information-no-match">
            <Text>{t("information.list.noMatch")}</Text>
            <Button size="xs" variant="default" onClick={() => setFilters(NO_FILTERS)}>
              {t("information.list.clearFilters")}
            </Button>
          </Stack>
        )}
        {data && data.length > 0 && (
          <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="information-list">
            {data.map((item) => (
              <li
                key={item.id}
                aria-current={item.id === infoId ? "true" : undefined}
                style={{
                  padding: "6px 8px",
                  borderRadius: 4,
                  background: item.id === infoId ? "var(--mantine-color-gray-1)" : undefined,
                }}
              >
                <Stack gap={2}>
                  <Group gap="xs" wrap="nowrap" align="flex-start">
                    <Link
                      to="/campaigns/$campaignId/information/{-$infoId}"
                      params={{ campaignId, infoId: item.id }}
                    >
                      {item.displayName}
                    </Link>
                    <InformationMarks draft={item.draft} rumor={item.rumor} />
                  </Group>
                  {item.about.length > 0 && (
                    <Text size="xs" c="dimmed" data-testid="information-about">
                      {t("information.list.linkedTo")}{" "}
                      {item.about
                        .map(
                          (entity) =>
                            `${entity.name}${entity.disambiguator ? ` (${entity.disambiguator})` : ""} · ${t(entityTypes[entity.type].labels.name)}`,
                        )
                        .join(", ")}
                    </Text>
                  )}
                </Stack>
              </li>
            ))}
          </ul>
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {infoId ? (
          <InformationSheet
            campaignId={campaignId}
            infoId={infoId}
            onDeleted={() => open(undefined)}
          />
        ) : (
          <Text c="dimmed">{t("information.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <InformationCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onCreated={(id) => {
            setCreating(false);
            open(id);
          }}
        />
      )}
    </Group>
  );
}
