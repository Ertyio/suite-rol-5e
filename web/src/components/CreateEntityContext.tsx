// SPDX-License-Identifier: AGPL-3.0-or-later
import { createContext, useContext, type ReactNode } from "react";

/** Entity types a selector can create (FR-027). */
export type CreatableKind = "npc" | "pc" | "organization" | "location" | "class";

/** What a selector asks for when the game master chooses "Crear <tipo> «texto»". */
export interface CreateEntityRequest {
  kind: CreatableKind;
  campaignId: string;
  name: string;
  /** Called with the id of the created entity, or of the existing one chosen in the duplicate-name flow. */
  onCreated: (id: string) => void;
  onClose: () => void;
}

/** Renders the creation dialog of a type. Provided by the app, which knows the features' dialogs. */
export type CreateEntityRenderer = (request: CreateEntityRequest) => ReactNode;

/**
 * Lets shared selectors open the creation dialogs of the features without importing them: `components/` stays
 * below `features/`, and the app wires the dialogs in (`app/createEntityDialogs.tsx`).
 */
export const CreateEntityContext = createContext<CreateEntityRenderer | null>(null);

export function useCreateEntity(): CreateEntityRenderer | null {
  return useContext(CreateEntityContext);
}
