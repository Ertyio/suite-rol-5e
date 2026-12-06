// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { RichTextEditor } from "./RichTextEditor";
import { useEntityWrite } from "./useEntityWrite";
import { useInvalidateWorld } from "./useInvalidateWorld";

interface Props {
  campaignId: string;
  /** Entity the new item is linked to at once (created from its sheet, FR-004). */
  aboutEntityId?: string;
  onClose: () => void;
  /** Called with the id of the created item, after the lists have been refreshed. */
  onCreated: (infoId: string) => void;
}

/** Creates an information item with an optional title and a required text (FR-004). */
export function InformationCreateModal({ campaignId, aboutEntityId, onClose, onCreated }: Props) {
  const { t } = useTranslation();
  const create = $api.useMutation("post", "/api/campaigns/{campaignId}/information");
  const invalidate = useInvalidateWorld();
  const { state, fail, reset } = useEntityWrite();
  const [title, setTitle] = useState("");
  const [text, setText] = useState("");
  const [blank, setBlank] = useState(false);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    reset();
    if (text.trim() === "") {
      setBlank(true);
      return;
    }
    setBlank(false);
    try {
      const created = await create.mutateAsync({
        params: { path: { campaignId } },
        body: {
          text,
          ...(title.trim() ? { title: title.trim() } : {}),
          ...(aboutEntityId ? { aboutEntityId } : {}),
        },
      });
      await invalidate();
      onCreated(created.id);
    } catch (error) {
      fail(error);
    }
  }

  return (
    <Modal opened onClose={onClose} title={t("information.create.title")} size="lg">
      <form onSubmit={(event) => void onSubmit(event)}>
        <Stack>
          {state.message && <Alert color="red">{state.message}</Alert>}
          <TextInput
            label={t("information.fields.title")}
            value={title}
            onChange={(event) => setTitle(event.currentTarget.value)}
            error={state.fieldErrors.title}
            data-autofocus
          />
          <RichTextEditor
            label={t("information.fields.text")}
            campaignId={campaignId}
            value={text}
            onChange={(markdown) => {
              setText(markdown);
              if (markdown.trim() !== "") setBlank(false);
            }}
            error={blank ? t("information.create.textRequired") : state.fieldErrors.text}
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("information.create.cancel")}
            </Button>
            <Button type="submit" loading={create.isPending}>
              {t("information.create.submit")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
