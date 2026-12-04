// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, List, Modal, Stack, Text, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { npcLabel } from "./npcLabel";

export interface DuplicateMatch {
  id: string;
  name: string;
  disambiguator?: string | null;
}

interface Props {
  matches: DuplicateMatch[];
  /** Disambiguator the user already typed, if any. */
  initialDisambiguator?: string;
  /** Message of the last attempt with a disambiguator (for instance "too long"), if it failed. */
  error?: string | null;
  pending: boolean;
  onOpen: (match: DuplicateMatch) => void;
  onConfirm: (disambiguator: string) => void;
  onCancel: () => void;
}

/** FR-013: lists the NPCs with the same name (each with "Abrir"), then asks for a disambiguator. */
export function DuplicateNameDialog(props: Props) {
  const { t } = useTranslation();
  const [disambiguator, setDisambiguator] = useState(props.initialDisambiguator ?? "");

  function submit(event: FormEvent) {
    event.preventDefault();
    props.onConfirm(disambiguator);
  }

  return (
    <Modal opened onClose={props.onCancel} title={t("npcs.duplicate.title")}>
      <form onSubmit={submit}>
        <Stack>
          <Text>{t("npcs.duplicate.intro")}</Text>
          <List listStyleType="none" spacing="xs" data-testid="duplicate-matches">
            {props.matches.map((match) => (
              <List.Item key={match.id}>
                <Group justify="space-between" wrap="nowrap">
                  <Text>{npcLabel(match)}</Text>
                  <Button
                    variant="default"
                    size="xs"
                    aria-label={t("npcs.duplicate.openNamed", { name: npcLabel(match) })}
                    onClick={() => props.onOpen(match)}
                  >
                    {t("npcs.duplicate.open")}
                  </Button>
                </Group>
              </List.Item>
            ))}
          </List>
          {props.error && <Alert color="red">{props.error}</Alert>}
          <TextInput
            label={t("npcs.duplicate.disambiguator")}
            description={t("npcs.duplicate.disambiguatorHelp")}
            value={disambiguator}
            onChange={(event) => setDisambiguator(event.currentTarget.value)}
            data-autofocus
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={props.onCancel}>
              {t("npcs.duplicate.cancel")}
            </Button>
            <Button type="submit" loading={props.pending} disabled={disambiguator.trim() === ""}>
              {t("npcs.duplicate.confirm")}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
