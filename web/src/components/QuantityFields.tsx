// SPDX-License-Identifier: AGPL-3.0-or-later
import { TextInput } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { parseQuantity, parseUnit, formatQuantity, UNIT_LIMIT } from "./quantity";
import type { LinkQuantity } from "./holdingApi";

/** What is in the two fields, as typed (a comma for the decimals). */
export interface QuantityDraft {
  quantity: string;
  unit: string;
}

export interface QuantityErrors {
  quantity?: string;
  unit?: string;
}

/** The draft of an existing link: the API's quantity with a comma, and its unit. */
export function draftOf(
  quantity: string | null | undefined,
  unit: string | null | undefined,
): QuantityDraft {
  return { quantity: formatQuantity(quantity), unit: unit ?? "" };
}

/** The text that goes to the API, or the field errors (keys of `holdings.errors`) when something is not valid. */
export function readDraft(
  draft: QuantityDraft,
): { value: LinkQuantity } | { errors: { quantity?: true; unit?: true } } {
  const quantity = parseQuantity(draft.quantity);
  const unit = parseUnit(draft.unit);
  if (quantity.ok && unit.ok) return { value: { quantity: quantity.value, unit: unit.value } };
  return {
    errors: { ...(quantity.ok ? {} : { quantity: true }), ...(unit.ok ? {} : { unit: true }) },
  };
}

interface Props {
  value: QuantityDraft;
  onChange: (next: QuantityDraft) => void;
  errors?: QuantityErrors;
  /** Puts the focus in "Cantidad" when it appears (a dialog). */
  focusQuantity?: boolean;
}

/** "Cantidad" and "Unidad", both optional (spec 016 FR-009, FR-015): the same two fields in every dialog. */
export function QuantityFields({ value, onChange, errors = {}, focusQuantity = false }: Props) {
  const { t } = useTranslation();
  return (
    <>
      <TextInput
        label={t("holdings.fields.quantity")}
        value={value.quantity}
        onChange={(event) => onChange({ ...value, quantity: event.currentTarget.value })}
        error={errors.quantity}
        inputMode="decimal"
        data-autofocus={focusQuantity ? true : undefined}
      />
      <TextInput
        label={t("holdings.fields.unit")}
        value={value.unit}
        onChange={(event) => onChange({ ...value, unit: event.currentTarget.value })}
        error={errors.unit}
        // The limit is checked when saving, so the typed text is never cut without a word.
        data-limit={UNIT_LIMIT}
      />
    </>
  );
}
