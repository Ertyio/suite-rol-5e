// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, List, Modal, Stack, Text } from "@mantine/core";
import { useTranslation } from "react-i18next";
import type { DuplicateMatch } from "../../components/DuplicateNameDialog";

interface Props {
  matches: DuplicateMatch[];
  onOpen: (match: DuplicateMatch) => void;
  /** Goes back to the name, to type another one. */
  onRename: () => void;
}

/**
 * The name of a class or trade is unique (spec 008 FR-001) and has no distinguishing mark, so unlike the other
 * duplicate dialogs this one only offers to open the existing class or to change the name.
 */
export function ClassDuplicateDialog({ matches, onOpen, onRename }: Props) {
  const { t } = useTranslation();
  return (
    <Modal opened onClose={onRename} title={t("classes.duplicate.title")}>
      <Stack>
        <Text>{t("classes.duplicate.intro")}</Text>
        <List listStyleType="none" spacing="xs" data-testid="duplicate-matches">
          {matches.map((match) => (
            <List.Item key={match.id}>
              <Group justify="space-between" wrap="nowrap">
                <Text>{match.name}</Text>
                <Button
                  variant="default"
                  size="xs"
                  aria-label={t("classes.duplicate.openNamed", { name: match.name })}
                  onClick={() => onOpen(match)}
                >
                  {t("classes.duplicate.open")}
                </Button>
              </Group>
            </List.Item>
          ))}
        </List>
        <Group justify="flex-end">
          <Button data-autofocus onClick={onRename}>
            {t("classes.duplicate.rename")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
