// SPDX-License-Identifier: AGPL-3.0-or-later
import { AppShell, Alert, Group, Loader, NavLink, Text, TextInput, Title } from "@mantine/core";
import { useHotkeys } from "@mantine/hooks";
import { Link, Outlet, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { parseProblem } from "../api/problems";
import { ExportButton } from "../features/portability/ExportButton";
import { ImportWarningsDialog } from "../features/portability/ImportWarningsDialog";
import { SearchOverlay } from "../features/search/SearchOverlay";
import { HistoryButtons } from "./HistoryButtons";
import { useScrollFollow } from "./useScrollFollow";
import { NotFoundPage } from "./NotFoundPage";

/** Frame of an open campaign: top bar (name, search box, AI slot), side bar and the content outlet. */
export function CampaignShell() {
  const { t } = useTranslation();
  const { campaignId } = useParams({ strict: false });
  const [searching, setSearching] = useState(false);
  useScrollFollow();
  // Ctrl+K / Cmd+K opens the search from anywhere, also while typing in a field (FR-027).
  useHotkeys([["mod+K", () => setSearching(true)]], [], true);
  const { data, isPending, error } = $api.useQuery("get", "/api/campaigns/{campaignId}", {
    params: { path: { campaignId: campaignId ?? "" } },
  });

  if (isPending) {
    return (
      <Group role="status" p="xl">
        <Loader size="sm" />
        <Text>{t("shell.loading")}</Text>
      </Group>
    );
  }
  if (error) {
    // A 404 may be `not-found` or the plain `about:blank` of a malformed id: both mean "no such campaign".
    if (parseProblem(error).status === 404) return <NotFoundPage />;
    return (
      <Alert color="red" m="xl">
        {t("shell.error")}
      </Alert>
    );
  }

  return (
    <AppShell header={{ height: 56 }} navbar={{ width: 200, breakpoint: 0 }} padding="md">
      <AppShell.Header>
        <Group h="100%" px="md" justify="space-between" wrap="nowrap">
          <Group wrap="nowrap">
            <HistoryButtons />
            <Link to="/">{t("shell.backToCampaigns")}</Link>
            <Title order={1} size="h4" data-testid="campaign-name">
              {data.name}
            </Title>
          </Group>
          <TextInput
            readOnly
            onClick={() => setSearching(true)}
            onKeyDown={(event) => {
              if (event.key === "Enter" || event.key === " ") {
                event.preventDefault();
                setSearching(true);
              }
            }}
            aria-label={t("shell.search")}
            placeholder={t("shell.searchPlaceholder")}
            data-testid="search-box"
            w={320}
          />
          <Group wrap="nowrap">
            <ExportButton campaignId={data.id} campaignName={data.name} />
            <div data-testid="ai-menu-slot" />
          </Group>
        </Group>
      </AppShell.Header>
      <AppShell.Navbar p="md" component="nav" aria-label={t("shell.sideBar")}>
        <NavLink
          label={t("shell.pcs")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/player-characters/{-$pcId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.npcs")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/npcs/{-$npcId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.locations")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/locations/{-$locationId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.organizations")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/organizations/{-$organizationId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.classes")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/character-classes/{-$classId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.concepts")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/concepts/{-$conceptId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.items")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/items/{-$itemId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.information")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/information/{-$infoId}"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.relations")}
          renderRoot={(props) => (
            <Link
              {...props}
              to="/campaigns/$campaignId/relations"
              params={{ campaignId: data.id }}
            />
          )}
        />
        <NavLink
          label={t("shell.images")}
          renderRoot={(props) => (
            <Link {...props} to="/campaigns/$campaignId/images" params={{ campaignId: data.id }} />
          )}
        />
      </AppShell.Navbar>
      <AppShell.Main component="main">
        <Outlet />
      </AppShell.Main>
      <ImportWarningsDialog campaignId={data.id} />
      <SearchOverlay campaignId={data.id} opened={searching} onClose={() => setSearching(false)} />
    </AppShell>
  );
}
