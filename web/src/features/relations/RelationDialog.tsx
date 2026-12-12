// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Checkbox, Group, Loader, Modal, Select, Stack, Text } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect } from "../../components/EntitySelect";
import {
  draftOf,
  QuantityFields,
  readDraft,
  type QuantityDraft,
  type QuantityErrors,
} from "../../components/QuantityFields";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { AttitudeFields } from "./AttitudeFields";
import { CategoriesInput } from "./CategoriesInput";
import { LabelInput } from "./LabelInput";
import type { Relation } from "./relationText";
import { VALIDITIES } from "./search";
import { SimilarLabelWarning } from "./SimilarLabelWarning";
import { TypedNotice } from "./TypedNotice";
import { TypedRelationHint } from "./TypedRelationHint";
import type { TypedKind } from "./typedKinds";
import { createBasic, optionKey, removeBasic, useTypedPair } from "./typedPair";
import { UnmarkDialog } from "./UnmarkDialog";
import { useEntityIndex } from "./useEntityIndex";

interface Props {
  campaignId: string;
  /** The relation to edit; without it the dialog creates one. */
  relationId?: string;
  /** The ends of a row with only typed links: they stay fixed and the label starts empty (spec 010 FR-008). */
  typedEnds?: { sourceId: string; targetId: string };
  /** The entity the section is filtered by: the new relation starts from it (spec 009 FR-009). */
  initialSourceId?: string;
  onClose: () => void;
}

/**
 * Create and edit dialog of a free relation (spec 009 FR-011, FR-012). When editing, the relation is read again
 * after the dialog opened, so the form never starts from a cached read that may predate a pending save.
 */
export function RelationDialog({
  campaignId,
  relationId,
  typedEnds,
  initialSourceId,
  onClose,
}: Props) {
  const { t } = useTranslation();
  const title = t(
    relationId || typedEnds ? "relations.dialog.editTitle" : "relations.dialog.createTitle",
  );
  return (
    <Modal opened onClose={onClose} title={title} size="lg">
      {relationId ? (
        <EditLoader campaignId={campaignId} relationId={relationId} onClose={onClose} />
      ) : (
        <RelationForm
          campaignId={campaignId}
          typedEnds={typedEnds}
          initialSourceId={initialSourceId}
          onClose={onClose}
        />
      )}
    </Modal>
  );
}

function EditLoader({
  campaignId,
  relationId,
  onClose,
}: {
  campaignId: string;
  relationId: string;
  onClose: () => void;
}) {
  const { t } = useTranslation();
  const query = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/relations/{relationId}",
    { params: { path: { campaignId, relationId } } },
    { gcTime: 0, staleTime: 0 },
  );
  if (query.isError) return <Alert color="red">{t("relations.dialog.loadError")}</Alert>;
  if (!query.isFetchedAfterMount || !query.data)
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("relations.dialog.loading")}</Text>
      </Group>
    );
  return <RelationForm campaignId={campaignId} relation={query.data} onClose={onClose} />;
}

function hasOptionalValue(relation: Relation | undefined): boolean {
  if (!relation) return false;
  return (
    Boolean(relation.inverseLabel) ||
    relation.categories.length > 0 ||
    relation.validity !== "UNSPECIFIED" ||
    relation.draft ||
    Boolean(relation.description)
  );
}

interface FormProps {
  campaignId: string;
  relation?: Relation;
  typedEnds?: { sourceId: string; targetId: string };
  initialSourceId?: string;
  onClose: () => void;
}

function RelationForm({ campaignId, relation, typedEnds, initialSourceId, onClose }: FormProps) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const index = useEntityIndex(campaignId);
  const { state, fail, reset } = useEntityWrite();
  const create = $api.useMutation("post", "/api/campaigns/{campaignId}/relations");
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/relations/{relationId}");
  const [sourceId, setSourceId] = useState<string | null>(
    relation?.source.id ?? typedEnds?.sourceId ?? initialSourceId ?? null,
  );
  const [targetId, setTargetId] = useState<string | null>(
    relation?.target.id ?? typedEnds?.targetId ?? null,
  );
  const [inverted, setInverted] = useState(false);
  const [label, setLabel] = useState(relation?.label ?? "");
  const [inverse, setInverse] = useState(relation?.inverseLabel ?? "");
  const [categories, setCategories] = useState<string[]>(relation?.categories ?? []);
  const [validity, setValidity] = useState(relation?.validity ?? "UNSPECIFIED");
  const [draft, setDraft] = useState(relation?.draft ?? false);
  const [description, setDescription] = useState(relation?.description ?? "");
  const [enrichOpen, setEnrichOpen] = useState(hasOptionalValue(relation));
  const [message, setMessage] = useState<string | null>(null);
  const [createdId, setCreatedId] = useState<string | null>(null);
  const [confirming, setConfirming] = useState(false);
  const [attitudeEdit, setAttitudeEdit] = useState<{ value: string; note: string } | null>(null);
  const [holdingEdit, setHoldingEdit] = useState<QuantityDraft | null>(null);
  const [holdingErrors, setHoldingErrors] = useState<QuantityErrors>({});
  const editing = relation !== undefined;
  const endsFixed = editing || typedEnds !== undefined;
  const source = sourceId ? index.get(sourceId) : undefined;
  const target = targetId ? index.get(targetId) : undefined;
  const typedPair = useTypedPair(campaignId, source, target);
  const { existing, marked } = typedPair;
  const existingKey = (link: { kind: string; source: { id: string } }) =>
    optionKey(link.kind, link.source.id);
  const attitudeMarked = typedPair.options.find(
    (option) => option.kind === "ATTITUDE_TOWARDS" && marked.includes(option.key),
  );
  const existingAttitude = existing.find((link) => link.kind === "ATTITUDE_TOWARDS");
  const attitude = {
    value: attitudeEdit?.value ?? existingAttitude?.attitude ?? "",
    note: attitudeEdit?.note ?? existingAttitude?.note ?? "",
  };
  // "Tiene" and "Está en" carry an optional quantity and unit, filled in when the relation exists (spec 016 FR-018).
  const holdingMarked = typedPair.options.find(
    (option) =>
      (option.kind === "HOLDS" || option.kind === "LOCATED_IN") && marked.includes(option.key),
  );
  const existingHolding = existing.find(
    (link) => link.kind === "HOLDS" || link.kind === "LOCATED_IN",
  );
  const holding =
    holdingEdit ?? draftOf(existingHolding?.quantity ?? null, existingHolding?.unit ?? null);
  const unmarked = existing.filter((link) => !marked.includes(existingKey(link)));
  // The label is optional while the typed links change: one marked or an existing one unmarked (spec 010 FR-007).
  const labelRequired = editing || (marked.length === 0 && unmarked.length === 0);
  // A marked category that is not offered (the lineage of a class is still loading after the ends changed) cannot be
  // saved: it would be skipped and the dialog would close as if it had been written.
  const unresolved = marked.some((key) => !typedPair.options.some((option) => option.key === key));
  const canSave =
    sourceId !== null &&
    !unresolved &&
    targetId !== null &&
    (label.trim() !== "" || !labelRequired) &&
    (!attitudeMarked || attitude.value !== "");

  function invert() {
    setSourceId(targetId);
    setTargetId(sourceId);
    setLabel(inverse);
    setInverse(label);
    setInverted((value) => !value);
  }

  /** Choosing the entity that is already the other end moves that one to the freed end, so no pair is ever equal. */
  function chooseSource(id: string | null) {
    if (id === null) return; // picking the chosen entity again must not clear the end
    if (id === targetId) setTargetId(sourceId);
    setSourceId(id);
  }

  function chooseTarget(id: string | null) {
    if (id === null) return;
    if (id === sourceId) setSourceId(targetId);
    setTargetId(id);
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!canSave) return;
    if (holdingMarked) {
      const read = readDraft(holding);
      if ("errors" in read) {
        setHoldingErrors({
          ...(read.errors.quantity ? { quantity: t("holdings.errors.quantity") } : {}),
          ...(read.errors.unit ? { unit: t("holdings.errors.unit") } : {}),
        });
        return;
      }
    }
    setHoldingErrors({});
    if (unmarked.length > 0) setConfirming(true);
    else void save();
  }

  /** One save: the free relation first, then the typed links that were unmarked, then the ones just marked. */
  async function save() {
    if (sourceId === null || targetId === null) return;
    setConfirming(false);
    reset();
    setMessage(null);
    let wrote = false;
    try {
      const freeId = relation?.id ?? createdId;
      if (freeId) {
        if (label.trim() !== "")
          await patch.mutateAsync({
            params: { path: { campaignId, relationId: freeId } },
            body: {
              label: label.trim(),
              inverseLabel: inverse.trim(),
              categories,
              validity,
              draft,
              description,
              ...(inverted && relation ? { invert: true } : {}),
            } as never,
          });
        wrote = true;
      } else if (label.trim() !== "") {
        const created = await create.mutateAsync({
          params: { path: { campaignId } },
          body: {
            sourceId,
            targetId,
            label: label.trim(),
            ...(inverse.trim() ? { inverseLabel: inverse.trim() } : {}),
            ...(categories.length > 0 ? { categories } : {}),
            ...(validity !== "UNSPECIFIED" ? { validity } : {}),
            ...(draft ? { draft } : {}),
            ...(description.trim() ? { description } : {}),
          },
        });
        wrote = true;
        const id = (created as { id?: string } | undefined)?.id;
        if (id) setCreatedId(id);
      }
    } catch (error) {
      const slug = parseProblem(error).slug;
      if (slug === "same-entity" || slug === "duplicate-relation")
        setMessage(t(`relations.dialog.problems.${slug}`));
      else fail(error);
      if (wrote) await invalidate();
      return;
    }
    try {
      for (const link of unmarked) {
        await removeBasic(campaignId, link);
      }
      for (const key of marked) {
        const option = typedPair.options.find((candidate) => candidate.key === key);
        if (!option) throw new Error(`the category ${key} cannot be resolved`);
        const stored = existing.find((link) => existingKey(link) === key);
        const changedAttitude = option.kind === "ATTITUDE_TOWARDS" && attitudeEdit !== null;
        const changedHolding =
          (option.kind === "HOLDS" || option.kind === "LOCATED_IN") && holdingEdit !== null;
        if (stored && !changedAttitude && !changedHolding) continue;
        const read = readDraft(holding);
        await createBasic(
          campaignId,
          option,
          attitude,
          "value" in read ? read.value : { quantity: null, unit: null },
        );
      }
    } catch (error) {
      const problem = parseProblem(error);
      if (
        problem.slug === "validation-failed" &&
        (problem.fields.quantity || problem.fields.unit)
      ) {
        setHoldingErrors({
          ...(problem.fields.quantity ? { quantity: t("holdings.errors.quantity") } : {}),
          ...(problem.fields.unit ? { unit: t("holdings.errors.unit") } : {}),
        });
      } else {
        setMessage(t(problemMessageKey(problem.slug)));
      }
      await invalidate();
      return;
    }
    await invalidate();
    onClose();
  }

  const availableHints: TypedKind[] = typedPair.options
    .filter((option) => option.source.id === sourceId && !marked.includes(option.key))
    .map((option) => option.kind);

  return (
    <form onSubmit={onSubmit}>
      <Stack>
        {(message ?? state.message) && <Alert color="red">{message ?? state.message}</Alert>}
        <EntitySelect
          campaignId={campaignId}
          kind="any"
          label={t("relations.dialog.from")}
          value={sourceId}
          onChange={chooseSource}
          disabled={endsFixed}
          focusOnMount={!endsFixed}
        />
        <LabelInput
          campaignId={campaignId}
          label={t("relations.dialog.label")}
          value={label}
          onChange={setLabel}
          error={state.fieldErrors.label}
          required={labelRequired}
        />
        <EntitySelect
          campaignId={campaignId}
          kind="any"
          label={t("relations.dialog.to")}
          value={targetId}
          onChange={chooseTarget}
          disabled={endsFixed}
        />
        {!editing && !typedEnds && sourceId && typedPair.ready && (
          <TypedNotice links={existing} fromId={sourceId} />
        )}
        <CategoriesInput
          campaignId={campaignId}
          value={categories}
          onChange={setCategories}
          basic={typedPair.options.map((option) => ({
            key: option.key,
            kind: option.kind,
            text: t(
              `relations.typed.${option.kind}.${option.source.id === sourceId ? "source" : "target"}`,
            ),
            marked: marked.includes(option.key),
          }))}
          onToggleBasic={typedPair.toggle}
        />
        {attitudeMarked && (
          <AttitudeFields
            value={attitude.value}
            note={attitude.note}
            onChange={(next) => setAttitudeEdit(next)}
          />
        )}
        {holdingMarked && (
          <QuantityFields value={holding} onChange={setHoldingEdit} errors={holdingErrors} />
        )}
        {editing && Boolean(relation?.inverseLabel) && (
          <Group>
            <Button variant="default" size="xs" onClick={invert}>
              {t("relations.dialog.invert")}
            </Button>
          </Group>
        )}
        {source && target && (
          <SimilarLabelWarning
            campaignId={campaignId}
            source={source}
            target={target}
            label={label}
            relationId={relation?.id}
          />
        )}
        {!editing && source && target && (
          <TypedRelationHint
            source={source}
            target={target}
            label={label}
            available={availableHints}
            onMark={(kind) => {
              const option = typedPair.options.find(
                (candidate) => candidate.kind === kind && candidate.source.id === sourceId,
              );
              if (option) typedPair.mark(option.key);
            }}
          />
        )}
        <div>
          <Button
            variant="subtle"
            size="xs"
            aria-expanded={enrichOpen}
            aria-controls="relation-enrich"
            onClick={() => setEnrichOpen((value) => !value)}
          >
            {enrichOpen ? "▾ " : "▸ "}
            {t("relations.dialog.enrich")}
          </Button>
          <div id="relation-enrich" hidden={!enrichOpen}>
            {enrichOpen && (
              <Stack mt="xs">
                <LabelInput
                  campaignId={campaignId}
                  label={t("relations.dialog.inverse")}
                  value={inverse}
                  onChange={setInverse}
                  error={state.fieldErrors.inverseLabel}
                />
                <Select
                  label={t("relations.dialog.validity")}
                  data={VALIDITIES.map((value) => ({
                    value,
                    label: t(`relations.validity.${value}`),
                  }))}
                  value={validity}
                  onChange={(next) => setValidity(next ?? "UNSPECIFIED")}
                  allowDeselect={false}
                />
                <Checkbox
                  label={t("relations.dialog.draft")}
                  checked={draft}
                  onChange={(event) => setDraft(event.currentTarget.checked)}
                />
                <RichTextEditor
                  label={t("relations.dialog.description")}
                  value={description}
                  onChange={setDescription}
                />
              </Stack>
            )}
          </div>
        </div>
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            {t("relations.dialog.cancel")}
          </Button>
          <Button type="submit" disabled={!canSave} loading={create.isPending || patch.isPending}>
            {t("relations.dialog.save")}
          </Button>
        </Group>
      </Stack>
      {confirming && sourceId && (
        <UnmarkDialog
          campaignId={campaignId}
          links={unmarked}
          fromId={sourceId}
          onConfirm={() => void save()}
          onCancel={() => setConfirming(false)}
        />
      )}
    </form>
  );
}
