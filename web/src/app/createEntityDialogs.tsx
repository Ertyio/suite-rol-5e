// SPDX-License-Identifier: AGPL-3.0-or-later
import type { CreateEntityRenderer } from "../components/CreateEntityContext";
import { ClassCreateModal } from "../features/character-classes/ClassCreateModal";
import { LocationCreateModal } from "../features/locations/LocationCreateModal";
import { NpcCreateModal } from "../features/npcs/NpcCreateModal";
import { OrgCreateModal } from "../features/organizations/OrgCreateModal";
import { PcCreateModal } from "../features/player-characters/PcCreateModal";

/** The creation dialog of each type, opened from the selectors' "Crear <tipo> «texto»" entries (FR-027). */
export const renderCreateEntityDialog: CreateEntityRenderer = ({
  kind,
  campaignId,
  name,
  onCreated,
  onClose,
}) => {
  switch (kind) {
    case "npc":
      return (
        <NpcCreateModal
          campaignId={campaignId}
          initialName={name}
          onClose={onClose}
          onOpenNpc={onCreated}
        />
      );
    case "pc":
      return (
        <PcCreateModal
          campaignId={campaignId}
          initialName={name}
          onClose={onClose}
          onOpenPc={(id) => onCreated(id)}
        />
      );
    case "organization":
      return (
        <OrgCreateModal
          campaignId={campaignId}
          initialName={name}
          onClose={onClose}
          onOpenOrganization={onCreated}
        />
      );
    case "location":
      return (
        <LocationCreateModal
          campaignId={campaignId}
          initialName={name}
          onClose={onClose}
          onOpenLocation={onCreated}
        />
      );
    case "class":
      return (
        <ClassCreateModal
          campaignId={campaignId}
          initialName={name}
          onClose={onClose}
          onOpenClass={onCreated}
        />
      );
  }
};
