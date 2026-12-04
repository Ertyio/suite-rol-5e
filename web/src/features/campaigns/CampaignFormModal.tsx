// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Modal, Stack, Textarea, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { fieldErrorKey, parseProblem, problemMessageKey } from "../../api/problems";
import { useInvalidateCampaigns } from "./useCampaignMutations";

type Campaign = components["schemas"]["CampaignDto"];

interface Props {
  /** The campaign to edit; absent to create a new one. */
  campaign?: Campaign;
  onClose: () => void;
}

/** Create / rename / describe form. Rendered only while open, so its state starts fresh each time. */
export function CampaignFormModal({ campaign, onClose }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateCampaigns();
  const create = $api.useMutation("post", "/api/campaigns");
  const patch = $api.useMutation("patch", "/api/campaigns/{campaignId}");
  const [name, setName] = useState(campaign?.name ?? "");
  const [description, setDescription] = useState(campaign?.description ?? "");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [message, setMessage] = useState<string | null>(null);
  const pending = create.isPending || patch.isPending;

  async function submit(event: FormEvent) {
    event.preventDefault();
    setFieldErrors({});
    setMessage(null);
    try {
      if (campaign) {
        // The PATCH body is typed as a generic object by the generator: send only what changed.
        const body: Record<string, string | null> = {};
        if (name !== campaign.name) body.name = name;
        if (description !== (campaign.description ?? "")) body.description = description || null;
        await patch.mutateAsync({
          params: { path: { campaignId: campaign.id } },
          body: body as never,
        });
      } else {
        await create.mutateAsync({ body: { name, description: description || null } });
      }
      await invalidate();
      onClose();
    } catch (error) {
      const problem = parseProblem(error);
      if (problem.slug === "campaign-name-taken") {
        setFieldErrors({ name: t(problemMessageKey(problem.slug)) });
      } else if (problem.slug === "validation-failed") {
        setFieldErrors(
          Object.fromEntries(
            Object.entries(problem.fields).map(([field, code]) => [field, t(fieldErrorKey(code))]),
          ),
        );
      } else {
        setMessage(t(problemMessageKey(problem.slug)));
      }
    }
  }

  return (
    <Modal
      opened
      onClose={onClose}
      title={t(campaign ? "campaigns.form.editTitle" : "campaigns.form.createTitle")}
    >
      <form onSubmit={(event) => void submit(event)}>
        <Stack>
          {message && <Alert color="red">{message}</Alert>}
          <TextInput
            label={t("campaigns.form.name")}
            value={name}
            onChange={(event) => setName(event.currentTarget.value)}
            error={fieldErrors.name}
            data-autofocus
          />
          <Textarea
            label={t("campaigns.form.description")}
            value={description}
            onChange={(event) => setDescription(event.currentTarget.value)}
            error={fieldErrors.description}
            minRows={2}
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("campaigns.form.cancel")}
            </Button>
            <Button type="submit" loading={pending}>
              {t("campaigns.form.save")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
