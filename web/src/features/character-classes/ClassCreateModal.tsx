// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { ClassDuplicateDialog } from "./ClassDuplicateDialog";

interface Props {
  campaignId: string;
  /** The name the dialog starts with (a selector's typed text). */
  initialName?: string;
  onClose: () => void;
  /** Called with the id of the created class, or of the existing one the user chose to open. */
  onOpenClass: (classId: string) => void;
}

/** Creates a class or trade with only its name (FR-001); on a repeated name offers to open the existing one. */
export function ClassCreateModal({ campaignId, initialName, onClose, onOpenClass }: Props) {
  const { t } = useTranslation();
  const create = $api.useMutation("post", "/api/campaigns/{campaignId}/character-classes");
  const invalidate = useInvalidateWorld();
  const { state, fail, reset } = useEntityWrite();
  const [name, setName] = useState(initialName ?? "");

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    reset();
    try {
      const created = await create.mutateAsync({
        params: { path: { campaignId } },
        body: { name },
      });
      await invalidate();
      onOpenClass(created.id);
    } catch (error) {
      fail(error);
    }
  }

  if (state.duplicate) {
    return (
      <ClassDuplicateDialog
        matches={state.duplicate}
        onOpen={(match) => {
          onClose();
          onOpenClass(match.id);
        }}
        onRename={reset}
      />
    );
  }

  return (
    <Modal opened onClose={onClose} title={t("classes.create.title")}>
      <form onSubmit={(event) => void onSubmit(event)}>
        <Stack>
          {state.message && <Alert color="red">{state.message}</Alert>}
          <TextInput
            label={t("classes.fields.name")}
            value={name}
            onChange={(event) => setName(event.currentTarget.value)}
            error={state.fieldErrors.name}
            data-autofocus
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("classes.create.cancel")}
            </Button>
            <Button type="submit" loading={create.isPending}>
              {t("classes.create.submit")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
