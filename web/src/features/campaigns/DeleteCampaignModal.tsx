// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, Modal, Stack, Text, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { useInvalidateCampaigns } from "./useCampaignMutations";

type Campaign = components["schemas"]["CampaignDto"];

/** Deletion with typed confirmation (FR-008): the button enables only on the exact, case-sensitive name. */
export function DeleteCampaignModal({
  campaign,
  onClose,
}: {
  campaign: Campaign;
  onClose: () => void;
}) {
  const { t } = useTranslation();
  const invalidate = useInvalidateCampaigns();
  const details = $api.useQuery("get", "/api/campaigns/{campaignId}", {
    params: { path: { campaignId: campaign.id } },
  });
  const remove = $api.useMutation("delete", "/api/campaigns/{campaignId}");
  const [typed, setTyped] = useState("");
  const [message, setMessage] = useState<string | null>(null);
  const confirmed = typed === campaign.name;

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!confirmed) return;
    setMessage(null);
    try {
      await remove.mutateAsync({
        params: { path: { campaignId: campaign.id }, query: { confirmName: typed } },
      });
      await invalidate();
      onClose();
    } catch (error) {
      setMessage(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const contents = details.data?.contents;

  return (
    <Modal opened onClose={onClose} title={t("campaigns.deleteDialog.title")}>
      <form onSubmit={(event) => void submit(event)}>
        <Stack>
          <Text>{t("campaigns.deleteDialog.warning", { name: campaign.name })}</Text>
          {details.isPending && (
            <Group role="status">
              <Loader size="sm" />
              <Text>{t("campaigns.deleteDialog.loading")}</Text>
            </Group>
          )}
          {contents && (
            <Text data-testid="delete-contents">
              {t("campaigns.deleteDialog.contents", {
                pcs: t("campaigns.deleteDialog.pcs", { count: contents.pcs }),
                npcs: t("campaigns.deleteDialog.npcs", { count: contents.npcs }),
                locations: t("campaigns.deleteDialog.locations", { count: contents.locations }),
                organizations: t("campaigns.deleteDialog.organizations", {
                  count: contents.organizations,
                }),
                classes: t("campaigns.deleteDialog.classes", { count: contents.characterClasses }),
                concepts: t("campaigns.deleteDialog.concepts", { count: contents.worldConcepts }),
                information: t("campaigns.deleteDialog.information", {
                  count: contents.information,
                }),
              })}
            </Text>
          )}
          {message && <Alert color="red">{message}</Alert>}
          <TextInput
            label={t("campaigns.deleteDialog.confirm")}
            value={typed}
            onChange={(event) => setTyped(event.currentTarget.value)}
            autoComplete="off"
            data-autofocus
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("campaigns.deleteDialog.cancel")}
            </Button>
            <Button type="submit" color="red" disabled={!confirmed} loading={remove.isPending}>
              {t("campaigns.deleteDialog.submit")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
