// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Card, Group, Loader, Stack, Text, Title } from "@mantine/core";
import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { ImportDialog } from "../portability/ImportDialog";
import { SystemInfoPage } from "../system/SystemInfoPage";
import { CampaignFormModal } from "./CampaignFormModal";
import { DeleteCampaignModal } from "./DeleteCampaignModal";
import classes from "./CampaignListPage.module.css";

type Campaign = components["schemas"]["CampaignDto"];
type Dialog =
  | { kind: "create" }
  | { kind: "import" }
  | { kind: "edit"; campaign: Campaign }
  | { kind: "delete"; campaign: Campaign }
  | null;

/** Home page: the campaigns, most recently used first (FR-004), and the system info in its footer. */
export function CampaignListPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { data, isPending, isError } = $api.useQuery("get", "/api/campaigns");
  const open = $api.useMutation("post", "/api/campaigns/{campaignId}/open");
  const [dialog, setDialog] = useState<Dialog>(null);
  const [openError, setOpenError] = useState<string | null>(null);

  async function openCampaign(campaign: Campaign) {
    setOpenError(null);
    try {
      await open.mutateAsync({ params: { path: { campaignId: campaign.id } } });
      await navigate({ to: "/campaigns/$campaignId", params: { campaignId: campaign.id } });
    } catch (error) {
      setOpenError(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  const close = () => setDialog(null);

  return (
    <Stack className={classes.page} component="main">
      <Group justify="space-between">
        <Title order={1}>{t("campaigns.title")}</Title>
        <Group gap="xs">
          <Button variant="default" onClick={() => setDialog({ kind: "import" })}>
            {t("portability.import.open")}
          </Button>
          <Button onClick={() => setDialog({ kind: "create" })}>{t("campaigns.create")}</Button>
        </Group>
      </Group>
      {openError && (
        <Alert color="red" role="alert">
          {openError}
        </Alert>
      )}
      {isPending && (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("campaigns.loading")}</Text>
        </Group>
      )}
      {isError && <Alert color="red">{t("campaigns.loadError")}</Alert>}
      {data?.length === 0 && <Text>{t("campaigns.empty")}</Text>}
      {data && data.length > 0 && (
        <Stack component="ul" className={classes.list}>
          {data.map((campaign) => (
            <Card component="li" key={campaign.id} withBorder>
              <Group justify="space-between" wrap="nowrap">
                <div>
                  <Title order={2} size="h4">
                    {campaign.name}
                  </Title>
                  {campaign.description && <Text c="dimmed">{campaign.description}</Text>}
                </div>
                <Group gap="xs" wrap="nowrap">
                  <Button
                    aria-label={t("campaigns.open", { name: campaign.name })}
                    onClick={() => void openCampaign(campaign)}
                  >
                    {t("campaigns.openLabel")}
                  </Button>
                  <Button
                    variant="default"
                    aria-label={t("campaigns.edit", { name: campaign.name })}
                    onClick={() => setDialog({ kind: "edit", campaign })}
                  >
                    {t("campaigns.editLabel")}
                  </Button>
                  <Button
                    variant="default"
                    color="red"
                    aria-label={t("campaigns.delete", { name: campaign.name })}
                    onClick={() => setDialog({ kind: "delete", campaign })}
                  >
                    {t("campaigns.deleteLabel")}
                  </Button>
                </Group>
              </Group>
            </Card>
          ))}
        </Stack>
      )}
      <SystemInfoPage />
      {dialog?.kind === "create" && <CampaignFormModal onClose={close} />}
      {dialog?.kind === "import" && <ImportDialog onClose={close} />}
      {dialog?.kind === "edit" && <CampaignFormModal campaign={dialog.campaign} onClose={close} />}
      {dialog?.kind === "delete" && (
        <DeleteCampaignModal campaign={dialog.campaign} onClose={close} />
      )}
    </Stack>
  );
}
