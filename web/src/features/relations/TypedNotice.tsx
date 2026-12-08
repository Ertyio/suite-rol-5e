// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { refLabel } from "../../components/EntitySelect";
import { isTypedKind, TYPED_KINDS, type TypedLink } from "./typedKinds";

/**
 * The notice of the typed links that already join the two ends, read from "Desde" (spec 010 FR-009): "Elira ya es
 * miembro de Gremio. Añade lo que esta relación tiene de propio." It never blocks saving.
 */
export function TypedNotice({ links, fromId }: { links: TypedLink[]; fromId: string }) {
  const { t } = useTranslation();
  const sentences = TYPED_KINDS.flatMap((kind) =>
    links
      .filter((link) => link.kind === kind && isTypedKind(link.kind))
      .map((link) =>
        link.source.id === fromId
          ? t("relations.alreadyTyped.sentence", {
              from: refLabel(link.source),
              already: t(`relations.typed.${kind}.already`),
              to: refLabel(link.target),
            })
          : t("relations.alreadyTyped.sentence", {
              from: refLabel(link.target),
              already: t(`relations.typed.${kind}.alreadyTarget`),
              to: refLabel(link.source),
            }),
      ),
  );
  if (sentences.length === 0) return null;
  const joined =
    sentences.length > 1
      ? `${sentences.slice(0, -1).join(", ")}${t("relations.alreadyTyped.and")}${sentences.at(-1)}`
      : sentences[0];
  return (
    <Alert color="blue" variant="light" data-testid="typed-notice" role="status" tabIndex={0}>
      {`${joined}. ${t("relations.alreadyTyped.suffix")}`}
    </Alert>
  );
}
