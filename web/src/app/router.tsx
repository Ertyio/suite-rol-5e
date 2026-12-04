// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  createRootRoute,
  createRoute,
  createRouter,
  Outlet,
  redirect,
  type RouterHistory,
} from "@tanstack/react-router";
import { NotFoundPage } from "./NotFoundPage";
import { CampaignShell } from "./CampaignShell";
import { CampaignListPage } from "../features/campaigns/CampaignListPage";
import { SectionPlaceholder } from "../features/campaigns/SectionPlaceholder";
import { NpcsPage } from "../features/npcs/NpcsPage";

const rootRoute = createRootRoute({ component: Outlet, notFoundComponent: NotFoundPage });

const homeRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: "/",
  component: CampaignListPage,
});

const campaignRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: "/campaigns/$campaignId",
  component: CampaignShell,
});

const campaignIndexRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "/",
  beforeLoad: ({ params }) => {
    throw redirect({ to: "/campaigns/$campaignId/npcs/{-$npcId}", params });
  },
});

const npcsRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "npcs/{-$npcId}",
  component: NpcsPage,
});

const locationsRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "locations/{-$locationId}",
  component: () => <SectionPlaceholder section="locations" />,
});

const routeTree = rootRoute.addChildren([
  homeRoute,
  campaignRoute.addChildren([campaignIndexRoute, npcsRoute, locationsRoute]),
]);

export function createAppRouter(history?: RouterHistory) {
  return createRouter({ routeTree, history });
}

declare module "@tanstack/react-router" {
  interface Register {
    router: ReturnType<typeof createAppRouter>;
  }
}
