// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { fieldErrorKey, parseProblem, problemMessageKey } from "../../api/problems";
import { useInvalidateLocations } from "./useInvalidateLocations";

interface Props {
  campaignId: string;
  locationId: string;
  onClose: () => void;
}

/** "Create NPC here" (FR-022): the NPC is created already frequenting the location; a repeated name asks for a disambiguator. */
export function LocationNpcCreateModal({ campaignId, locationId, onClose }: Props) {
  const { t } = useTranslation();
  const create = $api.useMutation(
    "post",
    "/api/campaigns/{campaignId}/locations/{locationId}/npcs",
  );
  const invalidate = useInvalidateLocations();
  const [name, setName] = useState("");
  const [disambiguator, setDisambiguator] = useState("");
  const [duplicate, setDuplicate] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    setMessage(null);
    setFieldErrors({});
    try {
      await create.mutateAsync({
        params: { path: { campaignId, locationId } },
        body: { name, ...(disambiguator.trim() ? { disambiguator } : {}) },
      });
      await invalidate();
      onClose();
    } catch (error) {
      const problem = parseProblem(error);
      if (problem.slug === "duplicate-name") setDuplicate(true);
      else if (problem.slug === "validation-failed")
        setFieldErrors(
          Object.fromEntries(
            Object.entries(problem.fields).map(([field, code]) => [field, t(fieldErrorKey(code))]),
          ),
        );
      else setMessage(t(problemMessageKey(problem.slug)));
    }
  }

  return (
    <Modal opened onClose={onClose} title={t("locations.npcs.createTitle")}>
      <form onSubmit={(event) => void onSubmit(event)}>
        <Stack>
          {message && <Alert color="red">{message}</Alert>}
          {duplicate && <Alert color="yellow">{t("locations.npcs.duplicate")}</Alert>}
          <TextInput
            label={t("locations.npcs.name")}
            value={name}
            onChange={(event) => setName(event.currentTarget.value)}
            error={fieldErrors.name}
            data-autofocus
          />
          {duplicate && (
            <TextInput
              label={t("locations.npcs.disambiguator")}
              value={disambiguator}
              onChange={(event) => setDisambiguator(event.currentTarget.value)}
              error={fieldErrors.disambiguator}
            />
          )}
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("locations.create.cancel")}
            </Button>
            <Button type="submit" loading={create.isPending}>
              {t("locations.create.submit")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
