// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, Modal, Stack, Text } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useDeleteImage, type Image } from "../../components/useImages";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

interface Props {
  campaignId: string;
  image: Image;
  /** The name to show: the saved one, or the one being saved. */
  name: string;
  onClose: () => void;
}

/** "¿Eliminar la imagen «name»?", naming the NPCs and PCs that would lose their portrait (FR-013). */
export function DeleteImageDialog({ campaignId, image, name, onClose }: Props) {
  const { t } = useTranslation();
  const remove = useDeleteImage(campaignId);
  const invalidate = useInvalidateWorld();
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);

  async function confirm() {
    setBusy(true);
    try {
      await remove(image.id);
      await invalidate();
      onClose();
    } catch {
      setFailed(true);
      setBusy(false);
    }
  }

  return (
    <Modal
      opened
      onClose={onClose}
      title={t("images.deleteDialog.title", { name })}
      transitionProps={{ duration: 0 }}
    >
      <Stack>
        {image.usedBy.length > 0 && (
          <Text>
            {t("images.deleteDialog.inUse", {
              names: image.usedBy.map((user) => user.name).join(", "),
              interpolation: { escapeValue: false },
            })}
          </Text>
        )}
        {failed && (
          <Text c="red" role="alert">
            {t("images.gallery.deleteFailed")}
          </Text>
        )}
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose} data-autofocus>
            {t("images.deleteDialog.cancel")}
          </Button>
          <Button color="red" onClick={() => void confirm()} loading={busy}>
            {t("images.deleteDialog.confirm")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
