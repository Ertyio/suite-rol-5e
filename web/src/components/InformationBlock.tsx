// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Alert, Button, Group, Select, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { parseProblem, problemMessageKey } from "../api/problems";
import { InformationCreateModal } from "./InformationCreateModal";
import { InformationMarks } from "./InformationMarks";
import { SheetGroup } from "./SheetGroup";
import { useEntityInformation } from "./useEntityInformation";
import { useInvalidateWorld } from "./useInvalidateWorld";

interface Props {
  campaignId: string;
  /** The PC, NPC, location or organization whose sheet shows the block. */
  entityId: string;
  /** Shows the "Información" title (the PC tab has its own). */
  titled?: boolean;
}

/**
 * Information items linked to one entity (FR-006): newest change first, each with its marks and a link that opens
 * it, a "×" to unlink, "Añadir información" (creates it already linked) and "Vincular información existente".
 */
export function InformationBlock({ campaignId, entityId, titled = true }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [creating, setCreating] = useState(false);
  const [linking, setLinking] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const { data, isPending, isError } = useEntityInformation(campaignId, entityId);
  const all = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/information",
    { params: { path: { campaignId } } },
    { enabled: linking },
  );
  const link = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/information/{infoId}/about/{entityId}",
  );
  const unlink = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/information/{infoId}/about/{entityId}",
  );

  async function write(action: () => Promise<unknown>) {
    setMessage(null);
    try {
      await action();
      await invalidate();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }
  const params = (infoId: string) => ({ params: { path: { campaignId, infoId, entityId } } });

  const linkedIds = new Set((data ?? []).map((item) => item.id));
  const options = (all.data ?? [])
    .filter((item) => !linkedIds.has(item.id))
    .map((item) => ({ value: item.id, label: item.displayName }));

  const top = (
    <>
      {message && <Alert color="red">{message}</Alert>}
      {linking && (
        <Select
          label={t("information.block.linkLabel")}
          data={options}
          searchable
          data-autofocus
          nothingFoundMessage={t("information.block.nothingFound")}
          onChange={(infoId) => {
            if (!infoId) return;
            setLinking(false);
            void write(() => link.mutateAsync(params(infoId)));
          }}
          onBlur={() => setLinking(false)}
        />
      )}
      {isPending && <Text role="status">{t("information.block.loading")}</Text>}
      {isError && (
        <Text c="red" size="sm">
          {t("information.block.error")}
        </Text>
      )}
      {/* The PC's tab keeps its empty text; a group without items is one line (spec 011 FR-004). */}
      {!titled && data && data.length === 0 && (
        <Text c="dimmed">{t("information.block.empty")}</Text>
      )}
    </>
  );

  return (
    <>
      <SheetGroup
        id={`${entityId}:information`}
        title={t("information.block.title")}
        kind="reference"
        editable
        uncut={!titled}
        showTitle={titled}
        listTestId="information-block-list"
        actions={
          <>
            <Button size="xs" variant="default" onClick={() => setCreating(true)}>
              {t("information.block.add")}
            </Button>
            {!linking && (
              <Button size="xs" variant="default" onClick={() => setLinking(true)}>
                {t("information.block.link")}
              </Button>
            )}
          </>
        }
        top={top}
        items={(data ?? []).map((item) => (
          <Group gap="xs" wrap="nowrap" key={item.id}>
            <Link
              to="/campaigns/$campaignId/information/{-$infoId}"
              params={{ campaignId, infoId: item.id }}
            >
              {item.displayName}
            </Link>
            <InformationMarks draft={item.draft} rumor={item.rumor} />
            <ActionIcon
              variant="subtle"
              color="gray"
              size="sm"
              aria-label={t("information.block.unlink", { name: item.displayName })}
              onClick={() => void write(() => unlink.mutateAsync(params(item.id)))}
            >
              {"×"}
            </ActionIcon>
          </Group>
        ))}
      />
      {creating && (
        <InformationCreateModal
          campaignId={campaignId}
          aboutEntityId={entityId}
          onClose={() => setCreating(false)}
          onCreated={() => setCreating(false)}
        />
      )}
    </>
  );
}
