// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Box, Group, Loader, Stack, Text, TextInput, Title } from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem } from "../../api/problems";
import type { components } from "../../api/schema";
import { CommonKnowledgeBlock } from "../../components/CommonKnowledgeBlock";
import { DeleteEntityMenu } from "../../components/DeleteEntityDialog";
import { DuplicateNameDialog } from "../../components/DuplicateNameDialog";
import { refLabel } from "../../components/EntitySelect";
import { FreeRelationsGroup } from "../../components/FreeRelationsGroup";
import { InformationBlock } from "../../components/InformationBlock";
import { MentionedInBlock } from "../../components/MentionedInBlock";
import { SecretPart } from "../../components/SecretPart";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useAutosaveField, useSaveQueue } from "../../components/useAutosaveField";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { ConceptTypesInput } from "./ConceptTypesInput";

type Concept = components["schemas"]["WorldConceptDto"];

interface Props {
  campaignId: string;
  conceptId: string;
  onOpenConcept: (conceptId: string) => void;
}

/** Loads the sheet; the form below is keyed by id so its state restarts when another concept is selected. */
export function ConceptSheet({ campaignId, conceptId, onOpenConcept }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isFetchedAfterMount, error } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/concepts/{conceptId}",
    { params: { path: { campaignId, conceptId } } },
  );
  // The form copies the entity once, so it waits for a read made after opening the sheet: a cached copy may
  // predate a save that ended after the sheet was closed.
  if ((isPending || !isFetchedAfterMount) && !error) {
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("concepts.sheet.loading")}</Text>
      </Group>
    );
  }
  if (error || !data) {
    const notFound = parseProblem(error).status === 404;
    return (
      <Alert color="red">{t(notFound ? "concepts.sheet.notFound" : "concepts.sheet.error")}</Alert>
    );
  }
  return (
    <ConceptForm
      key={data.id}
      campaignId={campaignId}
      concept={data}
      onOpenConcept={onOpenConcept}
    />
  );
}

function ConceptForm({
  campaignId,
  concept,
  onOpenConcept,
}: {
  campaignId: string;
  concept: Concept;
  onOpenConcept: (id: string) => void;
}) {
  const { t } = useTranslation();
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/concepts/{conceptId}");
  const invalidate = useInvalidateWorld();
  const { state, fail, reset } = useEntityWrite();
  const queue = useSaveQueue();
  const [saved, setSaved] = useState(concept);
  const [types, setTypes] = useState(concept.types);
  const typesRef = useRef(concept.types);
  const [typeSearch, setTypeSearch] = useState("");
  const [prefix] = useDebouncedValue(typeSearch.trim(), 150);
  const [justSaved, setJustSaved] = useState(false);

  const suggestions = $api.useQuery("get", "/api/campaigns/{campaignId}/concept-types", {
    params: { path: { campaignId }, query: { prefix } },
  });

  // The "Guardado" mark fades after a moment.
  useEffect(() => {
    if (!justSaved) return;
    const timer = setTimeout(() => setJustSaved(false), 2500);
    return () => clearTimeout(timer);
  }, [justSaved]);

  /** PATCHes only the given fields; returns the concept or `null` on failure. */
  async function send(body: Record<string, string | string[] | null>): Promise<Concept | null> {
    reset();
    try {
      const updated = await patch.mutateAsync({
        params: { path: { campaignId, conceptId: concept.id } },
        body: body as never,
      });
      setSaved(updated);
      setJustSaved(true);
      void invalidate();
      return updated;
    } catch (error) {
      setJustSaved(false);
      fail(error);
      return null;
    }
  }

  const name = useAutosaveField({
    saved: saved.name,
    queue,
    onRestore: reset,
    save: async (value) => (await send({ name: value }))?.name ?? null,
  });
  const disambiguator = useAutosaveField({
    saved: saved.disambiguator ?? "",
    queue,
    onRestore: reset,
    save: async (value) => {
      const updated = await send({ disambiguator: value.trim() || null });
      return updated ? (updated.disambiguator ?? "") : null;
    },
  });
  const description = useAutosaveField({
    saved: saved.description ?? "",
    queue,
    multiline: true,
    onRestore: reset,
    save: async (value) => {
      const updated = await send({ description: value || null });
      return updated ? (updated.description ?? "") : null;
    },
  });
  const secret = useAutosaveField({
    saved: saved.secret ?? "",
    queue,
    multiline: true,
    onRestore: reset,
    save: async (value) => {
      const updated = await send({ secret: value || null });
      return updated ? (updated.secret ?? "") : null;
    },
  });

  function changeTypes(next: string[]) {
    typesRef.current = next;
    setTypes(next);
    // Send the latest list when the queued save runs, so quick changes are never lost.
    const sent = next;
    void queue(async () => {
      const updated = await send({ types: typesRef.current });
      // Show the types as the server keeps them, unless a newer edit of the types is already waiting.
      if (updated && typesRef.current === sent) {
        typesRef.current = updated.types;
        setTypes(updated.types);
      }
    });
  }

  async function confirmDuplicate(value: string) {
    const typedName = name.value;
    const updated = await queue(() =>
      send({ name: typedName, disambiguator: value.trim() || null }),
    );
    if (!updated) disambiguator.setValue(value);
  }

  const heading = refLabel({ name: saved.name, disambiguator: saved.disambiguator });

  return (
    <>
      <Box component="section" aria-label={t("concepts.sheet.label", { name: heading })}>
        <Stack>
          <Group justify="space-between" align="flex-start" wrap="nowrap">
            <Title order={2} data-testid="concept-heading">
              {heading}
            </Title>
            <Group gap="xs" wrap="nowrap">
              {/* Always mounted so screen readers announce the text when it appears. */}
              <Text size="sm" c="green.9" role="status" aria-live="polite">
                {justSaved ? t("concepts.sheet.saved") : ""}
              </Text>
              <DeleteEntityMenu campaignId={campaignId} kind="WORLD_CONCEPT" id={concept.id} />
            </Group>
          </Group>
          {state.message && <Alert color="red">{state.message}</Alert>}
          <TextInput
            label={t("concepts.fields.name")}
            {...name.inputProps}
            error={state.fieldErrors.name}
          />
          <TextInput
            label={t("concepts.fields.disambiguator")}
            {...disambiguator.inputProps}
            error={state.fieldErrors.disambiguator}
          />
          <RichTextEditor
            label={t("concepts.fields.description")}
            campaignId={campaignId}
            entityId={concept.id}
            aliases
            {...description.editorProps}
            error={state.fieldErrors.description}
          />
          <CommonKnowledgeBlock campaignId={campaignId} sourceId={concept.id} />
          <ConceptTypesInput
            types={types}
            onChange={changeTypes}
            search={typeSearch}
            onSearchChange={setTypeSearch}
            suggestions={suggestions.data ?? []}
            error={state.fieldErrors.types}
          />
          <FreeRelationsGroup campaignId={campaignId} entityId={concept.id} />
          <InformationBlock campaignId={campaignId} entityId={concept.id} />
          <MentionedInBlock campaignId={campaignId} entityId={concept.id} />
          <SecretPart>
            <RichTextEditor
              ariaLabel={t("secret.title")}
              campaignId={campaignId}
              entityId={concept.id}
              aliases
              {...secret.editorProps}
              error={state.fieldErrors.secret}
            />
          </SecretPart>
        </Stack>
      </Box>
      {state.duplicate && (
        <DuplicateNameDialog
          texts="concepts.duplicate"
          matches={state.duplicate}
          initialDisambiguator={disambiguator.value}
          pending={patch.isPending}
          onOpen={(match) => {
            reset();
            name.reset();
            onOpenConcept(match.id);
          }}
          onConfirm={(value) => void confirmDuplicate(value)}
          onCancel={() => {
            reset();
            name.reset();
          }}
        />
      )}
    </>
  );
}
