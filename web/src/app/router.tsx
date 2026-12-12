// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  createRootRoute,
  createRoute,
  createRouter,
  Outlet,
  redirect,
  type RouterHistory,
} from "@tanstack/react-router";
import { trackHistory } from "./historyPosition";
import { NotFoundPage } from "./NotFoundPage";
import { CampaignShell } from "./CampaignShell";
import { CampaignListPage } from "../features/campaigns/CampaignListPage";
import { CharacterClassesPage } from "../features/character-classes/CharacterClassesPage";
import { ConceptsPage } from "../features/concepts/ConceptsPage";
import { ItemsPage } from "../features/items/ItemsPage";
import { ImagesPage } from "../features/images/ImagesPage";
import { InformationPage } from "../features/information/InformationPage";
import { LocationsPage } from "../features/locations/LocationsPage";
import { NpcsPage } from "../features/npcs/NpcsPage";
import { OrganizationsPage } from "../features/organizations/OrganizationsPage";
import { PlayerCharactersPage } from "../features/player-characters/PlayerCharactersPage";
import { RelationsPage } from "../features/relations/RelationsPage";
import { parsePcSearch } from "../features/player-characters/pcSearch";
import { parseRelationsSearch } from "../features/relations/search";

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
  component: LocationsPage,
});

const playerCharactersRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "player-characters/{-$pcId}",
  validateSearch: parsePcSearch,
  component: PlayerCharactersPage,
});

const organizationsRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "organizations/{-$organizationId}",
  component: OrganizationsPage,
});

const characterClassesRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "character-classes/{-$classId}",
  component: CharacterClassesPage,
});

const conceptsRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "concepts/{-$conceptId}",
  component: ConceptsPage,
});

const itemsRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "items/{-$itemId}",
  component: ItemsPage,
});

const informationRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "information/{-$infoId}",
  component: InformationPage,
});

const relationsRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "relations",
  validateSearch: parseRelationsSearch,
  component: RelationsPage,
});

const imagesRoute = createRoute({
  getParentRoute: () => campaignRoute,
  path: "images",
  component: ImagesPage,
});

const routeTree = rootRoute.addChildren([
  homeRoute,
  campaignRoute.addChildren([
    campaignIndexRoute,
    playerCharactersRoute,
    npcsRoute,
    locationsRoute,
    organizationsRoute,
    characterClassesRoute,
    conceptsRoute,
    itemsRoute,
    informationRoute,
    relationsRoute,
    imagesRoute,
  ]),
]);

export function createAppRouter(history?: RouterHistory) {
  const router = createRouter({ routeTree, history, scrollRestoration: true });
  trackHistory(router.history);
  return router;
}

declare module "@tanstack/react-router" {
  interface Register {
    router: ReturnType<typeof createAppRouter>;
  }
}
