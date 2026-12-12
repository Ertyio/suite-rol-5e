// SPDX-License-Identifier: AGPL-3.0-or-later
import { createContext, useContext, type ReactNode } from "react";
import type { EntityType } from "../entityTypes/types";

/** Entity types a selector can create (FR-027): those whose registry entry has a creation dialog. */
export type CreatableKind = EntityType;

/** What a selector asks for when the game master chooses "Crear <tipo> «texto»". */
export interface CreateEntityRequest {
  kind: CreatableKind;
  campaignId: string;
  name: string;
  /** Called with the id of the created entity, or of the existing one chosen in the duplicate-name flow. */
  onCreated: (id: string) => void;
  onClose: () => void;
}

/** Renders the creation dialog of a type. Provided by the app, from the entity type registry. */
export type CreateEntityRenderer = (request: CreateEntityRequest) => ReactNode;

/**
 * Lets shared selectors open the creation dialogs of the features: the app wires them in
 * (`app/createEntityDialogs.tsx`), so a selector rendered without the provider offers no creation.
 */
export const CreateEntityContext = createContext<CreateEntityRenderer | null>(null);

export function useCreateEntity(): CreateEntityRenderer | null {
  return useContext(CreateEntityContext);
}
