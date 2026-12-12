// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Badge, Button, Group, Loader, NavLink, Stack, Text, Title } from "@mantine/core";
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
import { ItemCreateModal } from "./ItemCreateModal";
import { ItemSheet } from "./ItemSheet";

/** Objects section: the alphabetical list (FR-002) with the selected sheet next to it, edited in place. */
export function ItemsPage() {
  const { t } = useTranslation();
  const { campaignId = "", itemId } = useParams({ strict: false });
  const navigate = useNavigate();
  // The filter is not remembered: it restarts when the section is left (FR-023).
  const [values, setValues] = useState<string[]>([]);
  const { data, isPending, isError } = $api.useQuery("get", "/api/campaigns/{campaignId}/items", {
    params: { path: { campaignId }, query: { value: valueParam(values) } },
  });
  const [creating, setCreating] = useState(false);

  const openItem = (id: string) =>
    void navigate({
      to: "/campaigns/$campaignId/items/{-$itemId}",
      params: { campaignId, itemId: id },
    });

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-items">
      <Stack w={260} miw={220} gap="sm" component="section" aria-label={t("items.list.label")}>
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("items.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("items.create.open")}
          </Button>
        </Group>
        <ClassificationFilter
          campaignId={campaignId}
          type="ITEM"
          kind="TYPE"
          value={values}
          onChange={setValues}
        />
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("items.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("items.list.error")}</Alert>}
        {data &&
          data.length === 0 &&
          (values.length > 0 ? (
            <NothingWithFilter onClear={() => setValues([])} />
          ) : (
            <Text>{t("items.list.empty")}</Text>
          ))}
        {data && data.length > 0 && (
          <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="item-list">
            {data.map((item) => (
              <li key={item.id}>
                <NavLink
                  label={refLabel(item)}
                  description={
                    item.types.length > 0 ? (
                      <Group component="span" gap={4} data-testid="item-types">
                        {item.types.map((type) => (
                          <Badge key={type} component="span" size="xs" variant="outline">
                            {type}
                          </Badge>
                        ))}
                      </Group>
                    ) : undefined
                  }
                  active={item.id === itemId}
                  aria-current={item.id === itemId ? "page" : undefined}
                  renderRoot={(props) => (
                    <Link
                      {...props}
                      to="/campaigns/$campaignId/items/{-$itemId}"
                      params={{ campaignId, itemId: item.id }}
                    />
                  )}
                />
              </li>
            ))}
          </ul>
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {itemId ? (
          <ItemSheet campaignId={campaignId} itemId={itemId} onOpenItem={openItem} />
        ) : (
          <Text c="dimmed">{t("items.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <ItemCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onOpenItem={(id) => {
            setCreating(false);
            openItem(id);
          }}
        />
      )}
    </Group>
  );
}
