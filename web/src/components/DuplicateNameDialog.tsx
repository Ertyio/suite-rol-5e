// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, List, Modal, Stack, Text, TextInput } from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { refLabel } from "./EntitySelect";

export interface DuplicateMatch {
  id: string;
  name: string;
  disambiguator?: string | null;
}

interface Props {
  /** i18n key group with `title`, `intro`, `open`, `openNamed`, `disambiguator`, `disambiguatorHelp`, `confirm`, `cancel`. */
  texts: string;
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

/** Duplicate-name dialog (spec 004 FR-013) with the wording of its entity: lists the matches, asks for a disambiguator. */
export function DuplicateNameDialog(props: Props) {
  const { t } = useTranslation();
  const [disambiguator, setDisambiguator] = useState(props.initialDisambiguator ?? "");

  function submit(event: FormEvent) {
    event.preventDefault();
    props.onConfirm(disambiguator);
  }

  return (
    <Modal opened onClose={props.onCancel} title={t(`${props.texts}.title`)}>
      <form onSubmit={submit}>
        <Stack>
          <Text>{t(`${props.texts}.intro`)}</Text>
          <List listStyleType="none" spacing="xs" data-testid="duplicate-matches">
            {props.matches.map((match) => (
              <List.Item key={match.id}>
                <Group justify="space-between" wrap="nowrap">
                  <Text>{refLabel(match)}</Text>
                  <Button
                    variant="default"
                    size="xs"
                    aria-label={t(`${props.texts}.openNamed`, { name: refLabel(match) })}
                    onClick={() => props.onOpen(match)}
                  >
                    {t(`${props.texts}.open`)}
                  </Button>
                </Group>
              </List.Item>
            ))}
          </List>
          {props.error && <Alert color="red">{props.error}</Alert>}
          <TextInput
            label={t(`${props.texts}.disambiguator`)}
            description={t(`${props.texts}.disambiguatorHelp`)}
            value={disambiguator}
            onChange={(event) => setDisambiguator(event.currentTarget.value)}
            data-autofocus
          />
          <Group justify="flex-end">
            <Button variant="default" onClick={props.onCancel}>
              {t(`${props.texts}.cancel`)}
            </Button>
            <Button type="submit" loading={props.pending} disabled={disambiguator.trim() === ""}>
              {t(`${props.texts}.confirm`)}
            </Button>
          </Group>
        </Stack>
      </form>
    </Modal>
  );
}
