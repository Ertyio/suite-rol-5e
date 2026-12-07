// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { RelationHeader } from "./RelationHeader";
import type { Relation } from "./relationText";

interface Props {
  campaignId: string;
  relation: Relation;
  fromId?: string;
  onClose: () => void;
}

/** Small confirmation of "×": shows the relation as in its header, then deletes it (spec 009 FR-014). */
export function DeleteRelationDialog({ campaignId, relation, fromId, onClose }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const remove = $api.useMutation("delete", "/api/campaigns/{campaignId}/relations/{relationId}");
  const [failure, setFailure] = useState<string | null>(null);

  async function confirm() {
    setFailure(null);
    try {
      await remove.mutateAsync({ params: { path: { campaignId, relationId: relation.id } } });
      await invalidate();
      onClose();
    } catch (error) {
      setFailure(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  return (
    <Modal opened onClose={onClose} title={t("relations.delete.title")} size="sm">
      <Stack>
        {failure && <Alert color="red">{failure}</Alert>}
        <RelationHeader campaignId={campaignId} relation={relation} fromId={fromId} links={false} />
        <Text size="sm">{t("relations.delete.irreversible")}</Text>
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            {t("relations.delete.cancel")}
          </Button>
          <Button color="red" loading={remove.isPending} onClick={() => void confirm()}>
            {t("relations.delete.submit")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
