// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Text } from "@mantine/core";
import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { refLabel } from "../../components/EntitySelect";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { AttitudeDialog } from "./AttitudeDialog";
import {
  admittedKinds,
  moveInside,
  putTypedLink,
  TYPED_KINDS,
  type TypedKind,
  type TypedLink,
} from "./typedKinds";
import type { IndexedEntity } from "./useEntityIndex";

interface Props {
  campaignId: string;
  source: IndexedEntity;
  target: IndexedEntity;
  /** Called after a typed link was created, so the dialog closes (spec 010 FR-007). */
  onCreated: () => void;
}

/**
 * Under "Etiqueta" of the creation dialog: the line "Relación de ficha:" with one button per kind the two ends
 * admit and that does not exist yet (spec 010 FR-007), and the notice of the typed links that already join them
 * (FR-009). Both read the typed links of the pair after the dialog opened, so a stale list never offers a duplicate.
 */
export function TypedSection({ campaignId, source, target, onCreated }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const labelId = useId();
  const [attitudeOpen, setAttitudeOpen] = useState(false);
  const [pending, setPending] = useState<TypedKind | null>(null);
  const [failure, setFailure] = useState<string | null>(null);
  const bothLocations = source.type === "LOCATION" && target.type === "LOCATION";
  const rows = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/relations",
    { params: { path: { campaignId }, query: { entityId: source.id, otherEntityId: target.id } } },
    { staleTime: 0 },
  );
  const sourceLocation = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}",
    { params: { path: { campaignId, locationId: source.id } } },
    { enabled: bothLocations, staleTime: 0 },
  );
  const targetLocation = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}",
    { params: { path: { campaignId, locationId: target.id } } },
    { enabled: bothLocations, staleTime: 0 },
  );

  const rowsReady = rows.isFetchedAfterMount && rows.data !== undefined;
  const existing: TypedLink[] = (rows.data ?? [])
    .flatMap((row) => row.typed)
    .filter((link) => link.source.id === source.id && link.target.id === target.id);
  const existingKinds = new Set(existing.map((link) => link.kind));

  // "Dentro de" needs a source with no parent and a target that is not inside it (a cycle would be refused).
  const insideOffered =
    bothLocations &&
    sourceLocation.isFetchedAfterMount &&
    targetLocation.isFetchedAfterMount &&
    sourceLocation.data !== undefined &&
    targetLocation.data !== undefined &&
    !sourceLocation.data.parentId &&
    !targetLocation.data.path.some((place) => place.id === source.id);
  const offered = !rowsReady
    ? []
    : admittedKinds(source.type, target.type).filter(
        (kind) => !existingKinds.has(kind) && (kind !== "INSIDE" || insideOffered),
      );

  async function create(kind: TypedKind) {
    if (kind === "ATTITUDE_TOWARDS") {
      setAttitudeOpen(true);
      return;
    }
    setPending(kind);
    setFailure(null);
    try {
      const { error } =
        kind === "INSIDE"
          ? await moveInside(campaignId, source.id, target.id)
          : await putTypedLink(campaignId, kind, source, target.id);
      if (error) throw error;
      await invalidate();
      onCreated();
    } catch (error) {
      setPending(null);
      setFailure(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const sentences = rowsReady
    ? TYPED_KINDS.flatMap((kind) =>
        existing
          .filter((link) => link.kind === kind)
          .map((link) =>
            t("relations.alreadyTyped.sentence", {
              from: refLabel(link.source),
              already: t(`relations.typed.${kind}.already`),
              to: refLabel(link.target),
            }),
          ),
      )
    : [];
  const joined =
    sentences.length > 1
      ? `${sentences.slice(0, -1).join(", ")}${t("relations.alreadyTyped.and")}${sentences.at(-1)}`
      : (sentences[0] ?? "");

  return (
    <>
      {offered.length > 0 && (
        <Group gap="xs" role="group" aria-labelledby={labelId} data-testid="typed-line">
          <Text size="sm" id={labelId}>
            {t("relations.typedLine")}
          </Text>
          {offered.map((kind) => (
            <Button
              key={kind}
              size="xs"
              variant="light"
              loading={pending === kind}
              data-testid="typed-button"
              data-kind={kind}
              onClick={() => void create(kind)}
            >
              {t(`relations.typed.${kind}.chip`)}
            </Button>
          ))}
        </Group>
      )}
      {failure && <Alert color="red">{failure}</Alert>}
      {joined && (
        <Alert color="blue" variant="light" data-testid="typed-notice" role="status" tabIndex={0}>
          {`${joined}. ${t("relations.alreadyTyped.suffix")}`}
        </Alert>
      )}
      {attitudeOpen && (
        <AttitudeDialog
          campaignId={campaignId}
          npc={source}
          pc={target}
          onClose={() => setAttitudeOpen(false)}
          onSaved={onCreated}
        />
      )}
    </>
  );
}
