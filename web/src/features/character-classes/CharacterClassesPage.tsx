// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, NavLink, Stack, Text, Title } from "@mantine/core";
import { Link, useNavigate, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { CharacterClassSheet } from "./CharacterClassSheet";
import { ClassCreateModal } from "./ClassCreateModal";

/** Classes and trades section: the alphabetical list (spec 008 FR-001) with the selected sheet next to it, edited in place. */
export function CharacterClassesPage() {
  const { t } = useTranslation();
  const { campaignId = "", classId } = useParams({ strict: false });
  const navigate = useNavigate();
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/character-classes",
    { params: { path: { campaignId } } },
  );
  const [creating, setCreating] = useState(false);

  const openClass = (id: string) =>
    void navigate({
      to: "/campaigns/$campaignId/character-classes/{-$classId}",
      params: { campaignId, classId: id },
    });

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-classes">
      <Stack w={260} miw={220} gap="sm" component="section" aria-label={t("classes.list.label")}>
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("classes.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("classes.create.open")}
          </Button>
        </Group>
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("classes.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("classes.list.error")}</Alert>}
        {data && data.length === 0 && <Text>{t("classes.list.empty")}</Text>}
        {data && data.length > 0 && (
          <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="class-list">
            {data.map((item) => (
              <li key={item.id}>
                <NavLink
                  label={item.name}
                  active={item.id === classId}
                  aria-current={item.id === classId ? "page" : undefined}
                  renderRoot={(props) => (
                    <Link
                      {...props}
                      to="/campaigns/$campaignId/character-classes/{-$classId}"
                      params={{ campaignId, classId: item.id }}
                    />
                  )}
                />
              </li>
            ))}
          </ul>
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {classId ? (
          <CharacterClassSheet campaignId={campaignId} classId={classId} onOpenClass={openClass} />
        ) : (
          <Text c="dimmed">{t("classes.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <ClassCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onOpenClass={(id) => {
            setCreating(false);
            openClass(id);
          }}
        />
      )}
    </Group>
  );
}
