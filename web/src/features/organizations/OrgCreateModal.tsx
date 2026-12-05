// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { DuplicateNameDialog } from "../../components/DuplicateNameDialog";
import { useEntityWrite } from "../../components/useEntityWrite";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

interface Props {
  campaignId: string;
  onClose: () => void;
  /** Name the dialog opens with (creating from a selector, FR-027). */
  initialName?: string;
  /** Called with the id of the created organization, or of the existing one the user chose to open. */
  onOpenOrganization: (organizationId: string) => void;
}

/** Creates an organization with only its name (FR-012); on a repeated name offers the duplicate dialog. */
export function OrgCreateModal({ campaignId, initialName, onClose, onOpenOrganization }: Props) {
  const { t } = useTranslation();
  const create = $api.useMutation("post", "/api/campaigns/{campaignId}/organizations");
  const invalidate = useInvalidateWorld();
  const { state, fail, reset } = useEntityWrite();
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
      onOpenOrganization(created.id);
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
        texts="organizations.duplicate"
        matches={state.duplicate}
        initialDisambiguator={disambiguator}
        pending={create.isPending}
        onOpen={(match) => {
          onClose();
          onOpenOrganization(match.id);
        }}
        onConfirm={(value) => void submit(value)}
        onCancel={onClose}
      />
    );
  }

  return (
    <Modal opened onClose={onClose} title={t("organizations.create.title")}>
      <form onSubmit={onSubmit}>
        <Stack>
          {state.message && <Alert color="red">{state.message}</Alert>}
          <TextInput
            label={t("organizations.fields.name")}
            value={name}
            onChange={(event) => setName(event.currentTarget.value)}
            error={state.fieldErrors.name}
            data-autofocus
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("organizations.create.cancel")}
            </Button>
            <Button type="submit" loading={create.isPending}>
              {t("organizations.create.submit")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
