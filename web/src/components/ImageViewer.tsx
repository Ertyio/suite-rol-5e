// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, Modal, Stack } from "@mantine/core";
import { useTranslation } from "react-i18next";
import { imageUrl } from "./Portrait";

interface Props {
  campaignId: string;
  imageId: string;
  /** Title of the view: the entity's name, or the image's. */
  name: string;
  onClose: () => void;
  /** Present on a portrait (FR-007); the gallery's view has none. */
  onChange?: () => void;
}

/**
 * The image enlarged over the page, as large as the window allows without exceeding its own size (FR-007). Esc, the
 * close button or a click outside the image close it.
 */
export function ImageViewer({ campaignId, imageId, name, onClose, onChange }: Props) {
  const { t } = useTranslation();
  return (
    <Modal
      opened
      onClose={onClose}
      title={name}
      centered
      size="auto"
      withCloseButton={false}
      transitionProps={{ duration: 0 }}
    >
      <Stack
        align="center"
        data-testid="image-viewer-body"
        onClick={(event) => {
          // Anything that is not the picture or a button counts as outside the image.
          if (!(event.target as HTMLElement).closest("img, button")) onClose();
        }}
      >
        <img
          src={imageUrl(campaignId, imageId)}
          alt={name}
          data-testid="image-viewer-image"
          style={{
            display: "block",
            maxWidth: "min(90vw, 100%)",
            maxHeight: "calc(100vh - 200px)",
            width: "auto",
            height: "auto",
          }}
        />
        <Group>
          {onChange && <Button onClick={onChange}>{t("images.viewer.change")}</Button>}
          <Button variant="default" onClick={onClose} data-autofocus>
            {t("images.viewer.close")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
