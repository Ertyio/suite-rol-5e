// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Checkbox, Group, Loader, Modal, Select, Stack, Text } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem } from "../../api/problems";
import { EntitySelect } from "../../components/EntitySelect";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { CategoriesInput } from "./CategoriesInput";
import { LabelInput } from "./LabelInput";
import type { Relation } from "./relationText";
import { VALIDITIES } from "./search";
import { SimilarLabelWarning } from "./SimilarLabelWarning";
import { TypedRelationHint } from "./TypedRelationHint";
import { TypedSection } from "./TypedSection";
import { useEntityIndex } from "./useEntityIndex";

interface Props {
  campaignId: string;
  /** The relation to edit; without it the dialog creates one. */
  relationId?: string;
  /** The entity the section is filtered by: the new relation starts from it (spec 009 FR-009). */
  initialSourceId?: string;
  onClose: () => void;
}

/**
 * Create and edit dialog of a free relation (spec 009 FR-011, FR-012). When editing, the relation is read again
 * after the dialog opened, so the form never starts from a cached read that may predate a pending save.
 */
export function RelationDialog({ campaignId, relationId, initialSourceId, onClose }: Props) {
  const { t } = useTranslation();
  const title = t(relationId ? "relations.dialog.editTitle" : "relations.dialog.createTitle");
  return (
    <Modal opened onClose={onClose} title={title} size="lg">
      {relationId ? (
        <EditLoader campaignId={campaignId} relationId={relationId} onClose={onClose} />
      ) : (
        <RelationForm campaignId={campaignId} initialSourceId={initialSourceId} onClose={onClose} />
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
  initialSourceId?: string;
  onClose: () => void;
}

function RelationForm({ campaignId, relation, initialSourceId, onClose }: FormProps) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const index = useEntityIndex(campaignId);
  const { state, fail, reset } = useEntityWrite();
  const create = $api.useMutation("post", "/api/campaigns/{campaignId}/relations");
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/relations/{relationId}");
  const [sourceId, setSourceId] = useState<string | null>(
    relation?.source.id ?? initialSourceId ?? null,
  );
  const [targetId, setTargetId] = useState<string | null>(relation?.target.id ?? null);
  const [inverted, setInverted] = useState(false);
  const [label, setLabel] = useState(relation?.label ?? "");
  const [inverse, setInverse] = useState(relation?.inverseLabel ?? "");
  const [categories, setCategories] = useState<string[]>(relation?.categories ?? []);
  const [validity, setValidity] = useState(relation?.validity ?? "UNSPECIFIED");
  const [draft, setDraft] = useState(relation?.draft ?? false);
  const [description, setDescription] = useState(relation?.description ?? "");
  const [enrichOpen, setEnrichOpen] = useState(hasOptionalValue(relation));
  const [message, setMessage] = useState<string | null>(null);
  const editing = relation !== undefined;
  const canSave = sourceId !== null && targetId !== null && label.trim() !== "";
  const source = sourceId ? index.get(sourceId) : undefined;
  const target = targetId ? index.get(targetId) : undefined;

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

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!canSave) return;
    reset();
    setMessage(null);
    try {
      if (relation) {
        await patch.mutateAsync({
          params: { path: { campaignId, relationId: relation.id } },
          body: {
            label: label.trim(),
            inverseLabel: inverse.trim(),
            categories,
            validity,
            draft,
            description,
            ...(inverted ? { invert: true } : {}),
          } as never,
        });
      } else {
        await create.mutateAsync({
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
      }
      await invalidate();
      onClose();
    } catch (error) {
      const slug = parseProblem(error).slug;
      if (slug === "same-entity" || slug === "duplicate-relation")
        setMessage(t(`relations.dialog.problems.${slug}`));
      else fail(error);
    }
  }

  return (
    <form onSubmit={(event) => void onSubmit(event)}>
      <Stack>
        {(message ?? state.message) && <Alert color="red">{message ?? state.message}</Alert>}
        <EntitySelect
          campaignId={campaignId}
          kind="any"
          label={t("relations.dialog.from")}
          value={sourceId}
          onChange={chooseSource}
          disabled={editing}
          focusOnMount={!editing}
        />
        <LabelInput
          campaignId={campaignId}
          label={t("relations.dialog.label")}
          value={label}
          onChange={setLabel}
          error={state.fieldErrors.label}
          required
        />
        <EntitySelect
          campaignId={campaignId}
          kind="any"
          label={t("relations.dialog.to")}
          value={targetId}
          onChange={chooseTarget}
          disabled={editing}
        />
        {!editing && source && target && (
          <TypedSection
            campaignId={campaignId}
            source={source}
            target={target}
            onCreated={onClose}
          />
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
            campaignId={campaignId}
            source={source}
            target={target}
            label={label}
            onAccepted={onClose}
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
                <CategoriesInput
                  campaignId={campaignId}
                  value={categories}
                  onChange={setCategories}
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
    </form>
  );
}
