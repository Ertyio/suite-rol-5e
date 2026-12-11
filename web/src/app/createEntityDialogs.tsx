// SPDX-License-Identifier: AGPL-3.0-or-later
import type { CreateEntityRenderer } from "../components/CreateEntityContext";
import { entityTypes } from "../entityTypes";

/** The creation dialog of each type, from the registry, opened from the selectors' "Crear <tipo> «texto»" entries (FR-027). */
export const renderCreateEntityDialog: CreateEntityRenderer = ({ kind, ...request }) =>
  entityTypes[kind].createDialog?.(request) ?? null;
