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
import { ConceptCreateModal } from "./ConceptCreateModal";
import { ConceptSheet } from "./ConceptSheet";

/** World concepts section: the alphabetical list (FR-002) with the selected sheet next to it, edited in place. */
export function ConceptsPage() {
  const { t } = useTranslation();
  const { campaignId = "", conceptId } = useParams({ strict: false });
  const navigate = useNavigate();
  // The filter is not remembered: it restarts when the section is left (FR-023).
  const [values, setValues] = useState<string[]>([]);
  const { data, isPending, isError } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/concepts",
    { params: { path: { campaignId }, query: { value: valueParam(values) } } },
  );
  const [creating, setCreating] = useState(false);

  const openConcept = (id: string) =>
    void navigate({
      to: "/campaigns/$campaignId/concepts/{-$conceptId}",
      params: { campaignId, conceptId: id },
    });

  return (
    <Group align="flex-start" wrap="nowrap" gap="xl" data-testid="section-concepts">
      <Stack w={260} miw={220} gap="sm" component="section" aria-label={t("concepts.list.label")}>
        <Group justify="space-between">
          <Title order={2} size="h3">
            {t("concepts.title")}
          </Title>
          <Button size="xs" onClick={() => setCreating(true)}>
            {t("concepts.create.open")}
          </Button>
        </Group>
        <ClassificationFilter
          campaignId={campaignId}
          type="WORLD_CONCEPT"
          kind="TYPE"
          value={values}
          onChange={setValues}
        />
        {isPending && (
          <Group role="status">
            <Loader size="sm" />
            <Text>{t("concepts.list.loading")}</Text>
          </Group>
        )}
        {isError && <Alert color="red">{t("concepts.list.error")}</Alert>}
        {data &&
          data.length === 0 &&
          (values.length > 0 ? (
            <NothingWithFilter onClear={() => setValues([])} />
          ) : (
            <Text>{t("concepts.list.empty")}</Text>
          ))}
        {data && data.length > 0 && (
          <ul style={{ listStyle: "none", margin: 0, padding: 0 }} data-testid="concept-list">
            {data.map((concept) => (
              <li key={concept.id}>
                <NavLink
                  label={refLabel(concept)}
                  description={
                    concept.types.length > 0 ? (
                      <Group component="span" gap={4} data-testid="concept-types">
                        {concept.types.map((type) => (
                          <Badge key={type} component="span" size="xs" variant="outline">
                            {type}
                          </Badge>
                        ))}
                      </Group>
                    ) : undefined
                  }
                  active={concept.id === conceptId}
                  aria-current={concept.id === conceptId ? "page" : undefined}
                  renderRoot={(props) => (
                    <Link
                      {...props}
                      to="/campaigns/$campaignId/concepts/{-$conceptId}"
                      params={{ campaignId, conceptId: concept.id }}
                    />
                  )}
                />
              </li>
            ))}
          </ul>
        )}
      </Stack>
      <div style={{ flex: 1, minWidth: 0 }}>
        {conceptId ? (
          <ConceptSheet campaignId={campaignId} conceptId={conceptId} onOpenConcept={openConcept} />
        ) : (
          <Text c="dimmed">{t("concepts.sheet.none")}</Text>
        )}
      </div>
      {creating && (
        <ConceptCreateModal
          campaignId={campaignId}
          onClose={() => setCreating(false)}
          onOpenConcept={(id) => {
            setCreating(false);
            openConcept(id);
          }}
        />
      )}
    </Group>
  );
}
