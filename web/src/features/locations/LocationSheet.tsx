// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Box, Button, Group, Loader, Stack, Text, TextInput, Title } from "@mantine/core";
import { useDebouncedValue } from "@mantine/hooks";
import { Link } from "@tanstack/react-router";
import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem } from "../../api/problems";
import type { components } from "../../api/schema";
import { CommonKnowledgeBlock } from "../../components/CommonKnowledgeBlock";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useAutosaveField, useSaveQueue } from "../../components/useAutosaveField";
import { DeleteEntityMenu } from "../../components/DeleteEntityDialog";
import { FreeRelationsGroup } from "../../components/FreeRelationsGroup";
import { SheetGroup } from "../../components/SheetGroup";
import { InformationBlock } from "../../components/InformationBlock";
import { MentionedInBlock } from "../../components/MentionedInBlock";
import { SecretPart } from "../../components/SecretPart";
import { EntitySelect, pathLabel, refLabel } from "../../components/EntitySelect";
import { DuplicateNameDialog } from "./DuplicateNameDialog";
import { LocationCreateModal } from "./LocationCreateModal";
import { LocationItems } from "./LocationItems";
import { LocationPeople } from "./LocationPeople";
import { LocationOrganizations } from "./LocationOrganizations";
import { TypesInput } from "./TypesInput";
import { useInvalidateLocations } from "./useInvalidateLocations";
import { useLocationWrite } from "./useLocationWrite";

type Location = components["schemas"]["LocationDto"];

interface Props {
  campaignId: string;
  locationId: string;
  onOpenLocation: (locationId: string) => void;
}

/** Loads the sheet; the form below is keyed by id so its state restarts when another location is selected. */
export function LocationSheet({ campaignId, locationId, onOpenLocation }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isFetchedAfterMount, error } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/locations/{locationId}",
    { params: { path: { campaignId, locationId } } },
  );
  // The form copies the entity once, so it waits for a read made after opening the sheet: a cached copy may
  // predate a save that ended after the sheet was closed.
  if ((isPending || !isFetchedAfterMount) && !error) {
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("locations.sheet.loading")}</Text>
      </Group>
    );
  }
  if (error || !data) {
    const notFound = parseProblem(error).status === 404;
    return (
      <Alert color="red">
        {t(notFound ? "locations.sheet.notFound" : "locations.sheet.error")}
      </Alert>
    );
  }
  return (
    <LocationForm
      key={data.id}
      campaignId={campaignId}
      location={data}
      onOpenLocation={onOpenLocation}
    />
  );
}

function LocationForm({
  campaignId,
  location,
  onOpenLocation,
}: {
  campaignId: string;
  location: Location;
  onOpenLocation: (id: string) => void;
}) {
  const { t } = useTranslation();
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/locations/{locationId}");
  const invalidate = useInvalidateLocations();
  const { state, fail, reset } = useLocationWrite();
  const queue = useSaveQueue();
  // The query keeps the sheet fresh (path and children also change from the tree); this holds the last save.
  const [saved, setSaved] = useState(location);
  const [types, setTypes] = useState(location.types);
  const typesRef = useRef(location.types);
  const [typeSearch, setTypeSearch] = useState("");
  const [prefix] = useDebouncedValue(typeSearch.trim(), 150);
  const [justSaved, setJustSaved] = useState(false);
  const [creatingInside, setCreatingInside] = useState(false);

  const suggestions = $api.useQuery("get", "/api/campaigns/{campaignId}/location-types", {
    params: { path: { campaignId }, query: { prefix } },
  });

  // Adopt what the server now says about the sheet (a move from the tree, a new child).
  const [seen, setSeen] = useState(location);
  if (seen !== location) {
    setSeen(location);
    setSaved(location);
  }

  // The "Guardado" mark fades after a moment.
  useEffect(() => {
    if (!justSaved) return;
    const timer = setTimeout(() => setJustSaved(false), 2500);
    return () => clearTimeout(timer);
  }, [justSaved]);

  /** PATCHes only the given fields; returns the location or `null` on failure. */
  async function send(body: Record<string, string | string[] | null>): Promise<Location | null> {
    reset();
    try {
      const updated = await patch.mutateAsync({
        params: { path: { campaignId, locationId: location.id } },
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

  const clearErrors = reset;
  const name = useAutosaveField({
    saved: saved.name,
    queue,
    onRestore: clearErrors,
    save: async (value) => (await send({ name: value }))?.name ?? null,
  });
  const disambiguator = useAutosaveField({
    saved: saved.disambiguator ?? "",
    queue,
    onRestore: clearErrors,
    save: async (value) => {
      const updated = await send({ disambiguator: value.trim() || null });
      return updated ? (updated.disambiguator ?? "") : null;
    },
  });
  const description = useAutosaveField({
    saved: saved.description ?? "",
    queue,
    multiline: true,
    onRestore: clearErrors,
    save: async (value) => {
      const updated = await send({ description: value || null });
      return updated ? (updated.description ?? "") : null;
    },
  });

  const secret = useAutosaveField({
    saved: saved.secret ?? "",
    queue,
    multiline: true,
    onRestore: clearErrors,
    save: async (value) => {
      const updated = await send({ secret: value || null });
      return updated ? (updated.secret ?? "") : null;
    },
  });

  function changeTypes(next: string[]) {
    typesRef.current = next;
    setTypes(next);
    // Send the latest list when the queued save runs, so quick changes are never lost.
    void queue(async () => {
      await send({ types: typesRef.current });
    });
  }

  function changeParent(parentId: string | null) {
    void queue(async () => {
      await send({ parentId });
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
      <Box component="section" aria-label={t("locations.sheet.label", { name: heading })}>
        <Stack>
          <Group justify="space-between" align="flex-start" wrap="nowrap">
            <Title order={2} data-testid="location-heading">
              {heading}
            </Title>
            <Group gap="xs" wrap="nowrap">
              {/* Always mounted so screen readers announce the text when it appears. */}
              <Text size="sm" c="green.9" role="status" aria-live="polite">
                {justSaved ? t("locations.sheet.saved") : ""}
              </Text>
              <DeleteEntityMenu campaignId={campaignId} kind="LOCATION" id={location.id} />
            </Group>
          </Group>
          <Text size="sm" data-testid="location-path">
            <Text span fw={600}>
              {`${t("locations.fields.path")}:`}
            </Text>{" "}
            {pathLabel(location.path)}
          </Text>
          {state.message && <Alert color="red">{state.message}</Alert>}
          <TextInput
            label={t("locations.fields.name")}
            {...name.inputProps}
            error={state.fieldErrors.name}
          />
          <TextInput
            label={t("locations.fields.disambiguator")}
            {...disambiguator.inputProps}
            error={state.fieldErrors.disambiguator}
          />
          <EntitySelect
            campaignId={campaignId}
            kind="LOCATION"
            label={t("locations.fields.parent")}
            placeholder={t("locations.fields.parentNone")}
            value={location.parentId ?? null}
            onChange={changeParent}
            excludeIds={[location.id]}
            clearable
            error={state.fieldErrors.parentId}
          />
          <RichTextEditor
            label={t("locations.fields.description")}
            campaignId={campaignId}
            entityId={location.id}
            aliases
            {...description.editorProps}
            error={state.fieldErrors.description}
          />
          <CommonKnowledgeBlock campaignId={campaignId} sourceId={location.id} />
          <TypesInput
            types={types}
            onChange={changeTypes}
            search={typeSearch}
            onSearchChange={setTypeSearch}
            suggestions={suggestions.data ?? []}
            error={state.fieldErrors.types}
          />
          <SheetGroup
            id={`${location.id}:children`}
            title={t("locations.fields.children")}
            kind="world"
            editable
            listTestId="location-children"
            actions={
              <Button size="xs" variant="default" onClick={() => setCreatingInside(true)}>
                {t("locations.create.inside")}
              </Button>
            }
            items={location.children.map((child) => (
              <Link
                key={child.id}
                to="/campaigns/$campaignId/locations/{-$locationId}"
                params={{ campaignId, locationId: child.id }}
              >
                {refLabel(child)}
              </Link>
            ))}
          />
          <LocationPeople
            campaignId={campaignId}
            locationId={location.id}
            locationName={refLabel(saved)}
            afterNpcs={(includeContained) => (
              <LocationItems
                campaignId={campaignId}
                locationId={location.id}
                locationName={refLabel(saved)}
                includeContained={includeContained}
              />
            )}
          />
          <LocationOrganizations campaignId={campaignId} locationId={location.id} />
          <FreeRelationsGroup campaignId={campaignId} entityId={location.id} />
          <InformationBlock campaignId={campaignId} entityId={location.id} />
          <MentionedInBlock campaignId={campaignId} entityId={location.id} />
          <SecretPart>
            <RichTextEditor
              ariaLabel={t("secret.title")}
              campaignId={campaignId}
              entityId={location.id}
              aliases
              {...secret.editorProps}
              error={state.fieldErrors.secret}
            />
          </SecretPart>
        </Stack>
      </Box>
      {creatingInside && (
        <LocationCreateModal
          campaignId={campaignId}
          parentId={location.id}
          onClose={() => setCreatingInside(false)}
          onOpenLocation={(id) => {
            setCreatingInside(false);
            onOpenLocation(id);
          }}
        />
      )}
      {state.duplicate && (
        <DuplicateNameDialog
          matches={state.duplicate}
          initialDisambiguator={disambiguator.value}
          pending={patch.isPending}
          onOpen={(match) => {
            reset();
            name.reset();
            onOpenLocation(match.id);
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
