// SPDX-License-Identifier: AGPL-3.0-or-later
import { Button, Group, Loader, Modal, Stack, Text, TextInput, Title } from "@mantine/core";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { filterImages } from "./filterImages";
import { ImageGrid } from "./ImageGrid";
import { Portrait } from "./Portrait";
import { UploadArea } from "./UploadArea";
import { useImages, type Image } from "./useImages";

interface Props {
  campaignId: string;
  name: string;
  /** The entity's current portrait, read from the sheet's live data (never copied here). */
  portraitImageId?: string | null;
  onClose: () => void;
  /** An image was picked or uploaded; `existing` is true when the file already was in the campaign (FR-003). */
  onPick: (image: Image, existing: boolean) => void;
  onRemove: () => void;
}

/** "Retrato de <name>": upload, the images of the campaign with a filter, and "Quitar retrato" (FR-006, FR-008). */
export function PortraitDialog({
  campaignId,
  name,
  portraitImageId,
  onClose,
  onPick,
  onRemove,
}: Props) {
  const { t } = useTranslation();
  const images = useImages(campaignId);
  const [filter, setFilter] = useState("");
  const shown = filterImages(images.data ?? [], filter);
  const galleryTitle = t("images.dialog.gallery");
  return (
    <Modal
      opened
      onClose={onClose}
      title={t("images.dialog.title", { name })}
      size="lg"
      transitionProps={{ duration: 0 }}
    >
      <Stack>
        {portraitImageId && (
          <Group data-testid="portrait-current" align="center">
            <Portrait campaignId={campaignId} imageId={portraitImageId} size={96} />
            <Button variant="default" color="red" onClick={onRemove}>
              {t("images.dialog.remove")}
            </Button>
          </Group>
        )}
        <UploadArea
          campaignId={campaignId}
          onUploaded={({ image, existing }) => onPick(image, existing)}
        />
        <Stack gap="xs" component="section" aria-label={galleryTitle}>
          <Title order={3} size="h5">
            {galleryTitle}
          </Title>
          <TextInput
            label={t("images.dialog.filter")}
            value={filter}
            onChange={(event) => setFilter(event.currentTarget.value)}
          />
          {images.isPending && (
            <Group role="status">
              <Loader size="sm" />
              <Text>{t("images.loading")}</Text>
            </Group>
          )}
          {images.isError && (
            <Text c="red" role="alert">
              {t("images.error")}
            </Text>
          )}
          {images.data && images.data.length === 0 && <Text c="dimmed">{t("images.empty")}</Text>}
          {images.data && images.data.length > 0 && shown.length === 0 && (
            <Text c="dimmed">{t("images.noMatch")}</Text>
          )}
          {images.data && (
            <ImageGrid
              campaignId={campaignId}
              images={shown}
              label={galleryTitle}
              onPick={(image) => onPick(image, false)}
            />
          )}
        </Stack>
      </Stack>
    </Modal>
  );
}
