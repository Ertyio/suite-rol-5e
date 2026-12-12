// SPDX-License-Identifier: AGPL-3.0-or-later
import { Link } from "@tanstack/react-router";
import type { ComponentProps, ReactNode } from "react";
import { entityTypes } from "./index";
import type { EntityType } from "./types";

interface Props {
  campaignId: string;
  type: EntityType;
  id: string;
  children: ReactNode;
}

/** A link to the sheet of an entity, whatever its type (spec 015 FR-010). */
export function EntitySheetLink({ campaignId, type, id, children }: Props) {
  // Each entry builds its route with `linkOptions`, which checks it against the route tree.
  const route = entityTypes[type].sheet(campaignId, id) as unknown as ComponentProps<typeof Link>;
  return <Link {...route}>{children}</Link>;
}
