// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { similarLabel } from "./relationText";
import type { IndexedEntity } from "./useEntityIndex";

interface Props {
  campaignId: string;
  source: IndexedEntity;
  target: IndexedEntity;
  label: string;
  /** The relation being edited, which is not compared with itself. */
  relationId?: string;
}

/**
 * Warns, without blocking, that another relation between the same two entities has a text that contains the typed
 * label or is contained in it (spec 009 FR-020).
 */
export function SimilarLabelWarning({ campaignId, source, target, label, relationId }: Props) {
  const { t } = useTranslation();
  const query = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/relations",
    {
      params: {
        path: { campaignId },
        query: { entityId: source.id, otherEntityId: target.id },
      },
    },
    { enabled: label.trim() !== "", staleTime: 0 },
  );
  if (label.trim() === "" || !query.data) return null;
  const text = similarLabel(
    query.data.flatMap((row) => (row.relation ? [row.relation] : [])),
    source.id,
    label,
    relationId,
  );
  if (text === null) return null;
  return (
    <Alert color="yellow" variant="light" data-testid="similar-label-warning" role="status">
      {t("relations.dialog.similar", { text, source: source.name, target: target.name })}
    </Alert>
  );
}
