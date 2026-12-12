// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, Modal, Stack, Text, TextInput } from "@mantine/core";
import { useEffect, useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { fetchEntityName } from "./mentionSearch";

/** The text with case, accents and edge spaces ignored: two texts that fold alike name the same thing (FR-011). */
export function foldText(text: string): string {
  return text
    .normalize("NFD")
    .replace(/\p{Diacritic}/gu, "")
    .toLowerCase()
    .trim();
}

/** What the dialog decides: the text to show and whether it is the mention's own or follows the name. */
export interface MentionTextResult {
  label: string;
  ownText: boolean;
}

interface Props {
  campaignId: string;
  /** The mentioned entity. */
  entityId: string;
  /** The text the mention shows now. */
  label: string;
  onSave: (result: MentionTextResult) => void;
  onClose: () => void;
}

/**
 * The dialog "Texto de la mención" (spec 017 FR-011): the shown text and the entity's name, "Guardar", "Mostrar el
 * nombre" and "Cancelar". A text equal to the name (ignoring case and accents) makes the mention follow the name; an
 * empty text cannot be saved. It is mounted only while open.
 */
export function MentionTextDialog({ campaignId, entityId, label, onSave, onClose }: Props) {
  const { t } = useTranslation();
  const [text, setText] = useState(label);
  const [name, setName] = useState<string | null>(null);
  useEffect(() => {
    let current = true;
    fetchEntityName(campaignId, entityId)
      .then((found) => current && setName(found))
      .catch(() => undefined);
    return () => {
      current = false;
    };
  }, [campaignId, entityId]);
  // Until the name is known, a text equal to it could not be told apart from an own text (review F5).
  const canSave = name !== null && text.trim() !== "";

  function submit(event: FormEvent) {
    event.preventDefault();
    if (!canSave) return;
    if (foldText(text) === foldText(name)) onSave({ label: name, ownText: false });
    else onSave({ label: text.trim(), ownText: true });
  }

  return (
    <Modal
      opened
      onClose={onClose}
      title={t("richText.mentionText.title")}
      returnFocus={false}
      transitionProps={{ duration: 0 }}
    >
      <form onSubmit={submit}>
        <Stack>
          <TextInput
            label={t("richText.mentionText.text")}
            value={text}
            onChange={(event) => setText(event.currentTarget.value)}
            data-autofocus
          />
          <Text size="sm">
            <Text span c="dimmed">
              {t("richText.mentionText.name")}{" "}
            </Text>
            <Text span fw={500} data-testid="mention-entity-name">
              {name ?? ""}
            </Text>
          </Text>
          <Group justify="space-between">
            <Button
              variant="default"
              disabled={name === null}
              onClick={() => name !== null && onSave({ label: name, ownText: false })}
            >
              {t("richText.mentionText.showName")}
            </Button>
            <Group>
              <Button variant="default" onClick={onClose}>
                {t("richText.mentionText.cancel")}
              </Button>
              <Button type="submit" disabled={!canSave}>
                {t("richText.mentionText.save")}
              </Button>
            </Group>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
