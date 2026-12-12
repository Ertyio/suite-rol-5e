// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, NavLink, Stack, Text, Title } from "@mantine/core";
import { Link, useNavigate, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import {
  ClassificationFilter,
  NothingWithFilter,
  valueParam,
} from "../../components/ClassificationFilter";
import { refLabel } from "../../components/EntitySelect";
import { OrgCreateModal } from "./OrgCreateModal";
import { OrgSheet } from "./OrgSheet";

/** Organizations section: the alphabetical list (FR-012) with the selected sheet next to it, edited in place. */
export function OrganizationsPage() {
  const { t } = useTranslation();
  const { campaignId = "", organizationId } = useParams({ strict: false });
  const navigate = useNavigate();
  // The filter is not remembered: it restarts when the section is left (FR-023).
  const [values, setValues] = useState<string[]>([]);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/organizations",
    { params: { path: { campaignId }, query: { value: valueParam(values) } } },
  );
  const [creating, setCreating] = useState(false);

  const openOrganization = (id: string) =>
    void navigate({
      to: "/campaigns/$campaignId/organizations/{-$organizationId}",
      params: { campaignId, organizationId: id },
    });

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-organizations">
      <Stack
        w={260}
        miw={220}
        gap="sm"
        component="section"
        aria-label={t("organizations.list.label")}
      >
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("organizations.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("organizations.create.open")}
          </Button>
        </Group>
        <ClassificationFilter
          campaignId={campaignId}
          type="ORGANIZATION"
          kind="TYPE"
          value={values}
          onChange={setValues}
        />
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("organizations.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("organizations.list.error")}</Alert>}
        {data &&
          data.length === 0 &&
          (values.length > 0 ? (
            <NothingWithFilter onClear={() => setValues([])} />
          ) : (
            <Text>{t("organizations.list.empty")}</Text>
          ))}
        {data && data.length > 0 && (
          <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="organization-list">
            {data.map((organization) => (
              <li key={organization.id}>
                <NavLink
                  label={refLabel(organization)}
                  active={organization.id === organizationId}
                  aria-current={organization.id === organizationId ? "page" : undefined}
                  renderRoot={(props) => (
                    <Link
                      {...props}
                      to="/campaigns/$campaignId/organizations/{-$organizationId}"
                      params={{ campaignId, organizationId: organization.id }}
                    />
                  )}
                />
              </li>
            ))}
          </ul>
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {organizationId ? (
          <OrgSheet
            campaignId={campaignId}
            organizationId={organizationId}
            onOpenOrganization={openOrganization}
          />
        ) : (
          <Text c="dimmed">{t("organizations.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <OrgCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onOpenOrganization={(id) => {
            setCreating(false);
            openOrganization(id);
          }}
        />
      )}
    </Group>
  );
}
