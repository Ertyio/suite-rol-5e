// SPDX-License-Identifier: AGPL-3.0-or-later
import { NativeSelect, TextInput } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { ATTITUDES } from "../npcs/npcDimensions";

export const NOTE_LIMIT = 500;

interface Props {
  value: string;
  note: string;
  onChange: (next: { value: string; note: string }) => void;
}

/**
 * "Valor" (required) and "Nota" (optional) of an attitude, shown in the relation dialog when "actitud hacia" is marked
 * (spec 010 FR-007). The texts of the values are those of the NPC sheet (spec 008).
 */
export function AttitudeFields({ value, note, onChange }: Props) {
  const { t } = useTranslation();
  return (
    <>
      <NativeSelect
        label={t("relations.attitude.value")}
        required
        value={value}
        onChange={(event) => onChange({ value: event.currentTarget.value, note })}
        data={[
          { value: "", label: t("relations.attitude.choose") },
          ...ATTITUDES.map((attitude) => ({
            value: attitude,
            label: t(`npcs.attitudes.values.${attitude}`),
          })),
        ]}
      />
      <TextInput
        label={t("relations.attitude.note")}
        maxLength={NOTE_LIMIT}
        value={note}
        onChange={(event) => onChange({ value, note: event.currentTarget.value })}
      />
    </>
  );
}
