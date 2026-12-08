// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Text } from "@mantine/core";
import { useTranslation } from "react-i18next";
import type { TypedKind } from "./typedKinds";
import { typedRelationFor, type TypedRelationKind } from "./typedRelation";
import type { IndexedEntity } from "./useEntityIndex";

interface Props {
  source: IndexedEntity;
  target: IndexedEntity;
  label: string;
  /** The typed kinds that the dialog offers as unmarked basic categories from "Desde" (spec 010 FR-007). */
  available: readonly TypedKind[];
  /** Marks the basic category of the kind in "Categorías"; nothing is created yet (spec 010 §8). */
  onMark: (kind: TypedKind) => void;
}

const KINDS: Record<TypedRelationKind, TypedKind> = {
  member: "MEMBER_OF",
  frequents: "FREQUENTS",
  knows: "KNOWS",
  operates: "OPERATES_IN",
};

/**
 * When the label names a typed link that the two ends admit ("miembro de", "frecuenta", "conoce", "opera en"),
 * offers to mark that basic category in "Categorías" (spec 009 FR-017, changed by spec 010 §8). It can be ignored.
 */
export function TypedRelationHint({ source, target, label, available, onMark }: Props) {
  const { t } = useTranslation();
  const named = typedRelationFor(label, source.type, target.type);
  if (!named) return null;
  const kind = KINDS[named];
  if (!available.includes(kind)) return null;
  return (
    <Alert color="blue" variant="light" data-testid="typed-relation-hint" role="group">
      <Group justify="space-between" wrap="nowrap" align="flex-start">
        <Text size="sm">
          {t("relations.hint.intro")}{" "}
          {t(`relations.hint.${named}`, { source: source.name, target: target.name })}
        </Text>
        <Button size="xs" onClick={() => onMark(kind)}>
          {t("relations.hint.accept")}
        </Button>
      </Group>
    </Alert>
  );
}
