// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  ActionIcon,
  Alert,
  Badge,
  Box,
  Button,
  Group,
  List,
  Loader,
  Menu,
  Modal,
  Stack,
  Switch,
  Text,
  TextInput,
  Title,
} from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import type { components } from "../../api/schema";
import { EntitySelect, refLabel } from "../../components/EntitySelect";
import { InformationMarks } from "../../components/InformationMarks";
import { RichTextEditor } from "../../components/RichTextEditor";
import { useAutosaveField, useSaveQueue } from "../../components/useAutosaveField";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

type Item = components["schemas"]["InfoItemDto"];
type About = components["schemas"]["AboutEntityDto"];

interface Props {
  campaignId: string;
  infoId: string;
  /** Called after the item has been deleted. */
  onDeleted: () => void;
}

/** Loads the sheet; the form below is keyed by id so its state restarts when another item is selected. */
export function InformationSheet({ campaignId, infoId, onDeleted }: Props) {
  const { t } = useTranslation();
  const { data, isPending, isFetchedAfterMount, error } = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/information/{infoId}",
    { params: { path: { campaignId, infoId } } },
  );
  // The form copies the item once, so it waits for a read made after opening the sheet: a cached copy may
  // predate a save that ended after the sheet was closed.
  if ((isPending || !isFetchedAfterMount) && !error) {
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("information.sheet.loading")}</Text>
      </Group>
    );
  }
  if (error || !data) {
    const notFound = parseProblem(error).status === 404;
    return (
      <Alert color="red">
        {t(notFound ? "information.sheet.notFound" : "information.sheet.error")}
      </Alert>
    );
  }
  return (
    <InformationForm key={data.id} campaignId={campaignId} item={data} onDeleted={onDeleted} />
  );
}

function entityRoute(type: string) {
  switch (type) {
    case "PC":
      return "/campaigns/$campaignId/player-characters/{-$pcId}" as const;
    case "NPC":
      return "/campaigns/$campaignId/npcs/{-$npcId}" as const;
    case "ORGANIZATION":
      return "/campaigns/$campaignId/organizations/{-$organizationId}" as const;
    default:
      return "/campaigns/$campaignId/locations/{-$locationId}" as const;
  }
}

function EntityLink({ campaignId, entity }: { campaignId: string; entity: About }) {
  const label = refLabel(entity);
  switch (entity.type) {
    case "PC":
      return (
        <Link to={entityRoute("PC")} params={{ campaignId, pcId: entity.id }}>
          {label}
        </Link>
      );
    case "NPC":
      return (
        <Link to={entityRoute("NPC")} params={{ campaignId, npcId: entity.id }}>
          {label}
        </Link>
      );
    case "ORGANIZATION":
      return (
        <Link to={entityRoute("ORGANIZATION")} params={{ campaignId, organizationId: entity.id }}>
          {label}
        </Link>
      );
    default:
      return (
        <Link to={entityRoute("LOCATION")} params={{ campaignId, locationId: entity.id }}>
          {label}
        </Link>
      );
  }
}

/** `item` is the live read (the links change from here and from other sheets); the fields copy it once. */
function InformationForm({
  campaignId,
  item,
  onDeleted,
}: {
  campaignId: string;
  item: Item;
  onDeleted: () => void;
}) {
  const { t } = useTranslation();
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}/information/{infoId}");
  const link = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/information/{infoId}/about/{entityId}",
  );
  const unlink = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/information/{infoId}/about/{entityId}",
  );
  const remove = $api.useMutation("delete", "/api/campaigns/{campaignId}/information/{infoId}");
  const invalidate = useInvalidateWorld();
  const { state, fail, reset } = useEntityWrite();
  const queue = useSaveQueue();
  const [saved, setSaved] = useState(item);
  const [draft, setDraft] = useState(item.draft);
  const [rumor, setRumor] = useState(item.rumor);
  const [justSaved, setJustSaved] = useState(false);
  const [linking, setLinking] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  // The "Guardado" mark fades after a moment.
  useEffect(() => {
    if (!justSaved) return;
    const timer = setTimeout(() => setJustSaved(false), 2500);
    return () => clearTimeout(timer);
  }, [justSaved]);

  /** PATCHes only the given fields; returns the item or `null` on failure. */
  async function send(body: Record<string, string | boolean | null>): Promise<Item | null> {
    reset();
    try {
      const updated = await patch.mutateAsync({
        params: { path: { campaignId, infoId: item.id } },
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

  const title = useAutosaveField({
    saved: saved.title ?? "",
    queue,
    onRestore: reset,
    save: async (value) => {
      const updated = await send({ title: value.trim() || null });
      return updated ? (updated.title ?? "") : null;
    },
  });
  const text = useAutosaveField({
    saved: saved.text,
    queue,
    multiline: true,
    onRestore: reset,
    save: async (value) => {
      // An empty text is never sent: the server keeps the last text and the sheet says it is required (FR-003).
      if (value.trim() === "") return null;
      const updated = await send({ text: value });
      return updated ? updated.text : null;
    },
  });

  function changeMark(field: "draft" | "rumor", next: boolean) {
    (field === "draft" ? setDraft : setRumor)(next);
    void queue(async () => {
      const updated = await send({ [field]: next });
      const kept = updated ?? saved;
      (field === "draft" ? setDraft : setRumor)(kept[field]);
    });
  }

  async function write(action: () => Promise<unknown>) {
    setMessage(null);
    try {
      await action();
      await invalidate();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }
  const aboutParams = (entityId: string) => ({
    params: { path: { campaignId, infoId: item.id, entityId } },
  });

  async function confirmDelete() {
    setMessage(null);
    try {
      await remove.mutateAsync({ params: { path: { campaignId, infoId: item.id } } });
      setConfirming(false);
      await invalidate();
      onDeleted();
    } catch (error) {
      setConfirming(false);
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const heading = saved.displayName;
  const blank = text.value.trim() === "";

  return (
    <>
      <Box component="section" aria-label={t("information.sheet.label", { name: heading })}>
        <Stack>
          <Group justify="space-between" align="flex-start" wrap="nowrap">
            <Group gap="xs" wrap="nowrap" align="center">
              <Title order={2} data-testid="information-heading">
                {heading}
              </Title>
              <InformationMarks draft={draft} rumor={rumor} />
            </Group>
            <Group gap="xs" wrap="nowrap">
              {/* Always mounted so screen readers announce the text when it appears. */}
              <Text size="sm" c="green.9" role="status" aria-live="polite">
                {justSaved ? t("information.sheet.saved") : ""}
              </Text>
              <Menu position="bottom-end">
                <Menu.Target>
                  <ActionIcon
                    variant="subtle"
                    color="gray"
                    aria-label={t("information.sheet.menu")}
                  >
                    {"⋯"}
                  </ActionIcon>
                </Menu.Target>
                <Menu.Dropdown>
                  <Menu.Item color="red" onClick={() => setConfirming(true)}>
                    {t("information.sheet.delete")}
                  </Menu.Item>
                </Menu.Dropdown>
              </Menu>
            </Group>
          </Group>
          {state.message && <Alert color="red">{state.message}</Alert>}
          {message && <Alert color="red">{message}</Alert>}
          <TextInput
            label={t("information.fields.title")}
            {...title.inputProps}
            error={state.fieldErrors.title}
          />
          <Group role="group" aria-label={t("information.sheet.marks")}>
            <Switch
              label={t("information.fields.draft")}
              checked={draft}
              onChange={(event) => changeMark("draft", event.currentTarget.checked)}
            />
            <Switch
              label={t("information.fields.rumor")}
              checked={rumor}
              onChange={(event) => changeMark("rumor", event.currentTarget.checked)}
            />
          </Group>
          <RichTextEditor
            label={t("information.fields.text")}
            campaignId={campaignId}
            entityId={item.id}
            {...text.editorProps}
            error={blank ? t("information.sheet.textRequired") : state.fieldErrors.text}
          />
          <Stack gap="xs" component="section" aria-label={t("information.sheet.aboutTitle")}>
            <Group justify="space-between">
              <Title order={3} size="h5">
                {t("information.sheet.aboutTitle")}
              </Title>
              {!linking && (
                <Button size="xs" variant="default" onClick={() => setLinking(true)}>
                  {t("information.sheet.linkOpen")}
                </Button>
              )}
            </Group>
            {linking && (
              <EntitySelect
                campaignId={campaignId}
                kind="entity"
                label={t("information.sheet.linkLabel")}
                excludeIds={item.about.map((entity) => entity.id)}
                focusOnMount
                onChange={(entityId) => {
                  if (!entityId) return;
                  setLinking(false);
                  void write(() => link.mutateAsync(aboutParams(entityId)));
                }}
              />
            )}
            {item.about.length === 0 && <Text c="dimmed">{t("information.sheet.aboutEmpty")}</Text>}
            {item.about.length > 0 && (
              <List listStyleType="none" spacing={4} data-testid="information-about-list">
                {item.about.map((entity) => (
                  <List.Item key={entity.id}>
                    <Group gap="xs" wrap="nowrap">
                      <Badge size="sm" variant="light">
                        {t(`entitySelect.types.${entity.type}`)}
                      </Badge>
                      <EntityLink campaignId={campaignId} entity={entity} />
                      <ActionIcon
                        variant="subtle"
                        color="gray"
                        size="sm"
                        aria-label={t("information.sheet.unlink", { name: refLabel(entity) })}
                        onClick={() => void write(() => unlink.mutateAsync(aboutParams(entity.id)))}
                      >
                        {"×"}
                      </ActionIcon>
                    </Group>
                  </List.Item>
                ))}
              </List>
            )}
          </Stack>
        </Stack>
      </Box>
      <Modal
        opened={confirming}
        onClose={() => setConfirming(false)}
        title={t("information.delete.title")}
      >
        <Stack>
          <Text>{t("information.delete.message", { count: item.about.length })}</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setConfirming(false)}>
              {t("information.delete.cancel")}
            </Button>
            <Button color="red" loading={remove.isPending} onClick={() => void confirmDelete()}>
              {t("information.delete.submit")}
            </Button>
          </Group>
        </Stack>
      </Modal>
    </>
  );
}
