// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { DuplicateNameDialog } from "./DuplicateNameDialog";
import { useInvalidateNpcs } from "./useInvalidateNpcs";
import { useNpcWrite } from "./useNpcWrite";

interface Props {
  campaignId: string;
  onClose: () => void;
  /** Name the dialog opens with (creating from a selector, FR-027). */
  initialName?: string;
  /** Called with the id of the created NPC, or of the existing one the user chose to open. */
  onOpenNpc: (npcId: string) => void;
}

/** Creates an NPC with only its name (FR-010); on a repeated name offers the duplicate dialog (FR-013). */
export function NpcCreateModal({ campaignId, initialName, onClose, onOpenNpc }: Props) {
  const { t } = useTranslation();
  const create = $api.useMutation("post", "/api/campaigns/{campaignId}/npcs");
  const invalidate = useInvalidateNpcs();
  const { state, fail, reset } = useNpcWrite();
  const [name, setName] = useState(initialName ?? "");
  const [disambiguator, setDisambiguator] = useState("");

  async function submit(withDisambiguator: string) {
    reset();
    try {
      const created = await create.mutateAsync({
        params: { path: { campaignId } },
        body: { name, ...(withDisambiguator.trim() ? { disambiguator: withDisambiguator } : {}) },
      });
      await invalidate();
      onOpenNpc(created.id);
    } catch (error) {
      setDisambiguator(withDisambiguator);
      fail(error);
    }
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    void submit("");
  }

  if (state.duplicate) {
    return (
      <DuplicateNameDialog
        matches={state.duplicate}
        initialDisambiguator={disambiguator}
        pending={create.isPending}
        onOpen={(match) => {
          onClose();
          onOpenNpc(match.id);
        }}
        onConfirm={(value) => void submit(value)}
        onCancel={onClose}
      />
    );
  }

  return (
    <Modal opened onClose={onClose} title={t("npcs.create.title")}>
      <form onSubmit={onSubmit}>
        <Stack>
          {state.message && <Alert color="red">{state.message}</Alert>}
          <TextInput
            label={t("npcs.fields.name")}
            value={name}
            onChange={(event) => setName(event.currentTarget.value)}
            error={state.fieldErrors.name}
            data-autofocus
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("npcs.create.cancel")}
            </Button>
            <Button type="submit" loading={create.isPending}>
              {t("npcs.create.submit")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
