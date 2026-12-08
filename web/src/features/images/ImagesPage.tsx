// SPDX-License-Identifier: AGPL-3.0-or-later
import { Group, Loader, SimpleGrid, Stack, Text, TextInput, Title } from "@mantine/core";
import { useParams } from "@tanstack/react-router";
import { useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { parseProblem } from "../../api/problems";
import { filterImages } from "../../components/filterImages";
import { ImageViewer } from "../../components/ImageViewer";
import { UploadArea } from "../../components/UploadArea";
import { useImages, useRenameImage, type Image } from "../../components/useImages";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { useSaveQueue } from "../../components/useAutosaveField";
import { DeleteImageDialog } from "./DeleteImageDialog";
import { ImageCard } from "./ImageCard";

/**
 * The "Imágenes" section (spec 012 FR-011 to FR-013): upload of several files at once, a filter, the grid of the
 * campaign's images with who uses each one, the enlarged view and, per image, rename in place and delete.
 */
export function ImagesPage() {
  const { t } = useTranslation();
  const { campaignId = "" } = useParams({ strict: false });
  const images = useImages(campaignId);
  const rename = useRenameImage(campaignId);
  const invalidate = useInvalidateWorld();
  const queue = useSaveQueue();
  const [filter, setFilter] = useState("");
  const [existing, setExisting] = useState(false);
  const [viewing, setViewing] = useState<string | null>(null);
  const [deleting, setDeleting] = useState<string | null>(null);
  const [renameError, setRenameError] = useState<string | null>(null);
  // Names being saved, shown at once and dropped when the queries have been read again, so reopening the field
  // meanwhile shows the name being saved and not the older one.
  const [pending, setPending] = useState<Record<string, string>>({});
  const inFlight = useRef<Record<string, number>>({});

  function save(image: Image, name: string) {
    setRenameError(null);
    setPending((all) => ({ ...all, [image.id]: name }));
    inFlight.current[image.id] = (inFlight.current[image.id] ?? 0) + 1;
    void queue(async () => {
      try {
        await rename(image.id, name);
        await invalidate();
      } catch (error) {
        const code = parseProblem(error).fields.name;
        setRenameError(code ? t(`fieldErrors.${code}`) : t("images.gallery.renameFailed"));
      } finally {
        const left = (inFlight.current[image.id] ?? 1) - 1;
        inFlight.current[image.id] = left;
        if (left === 0)
          setPending((all) =>
            Object.fromEntries(Object.entries(all).filter(([id]) => id !== image.id)),
          );
      }
    });
  }

  const shown = filterImages(images.data ?? [], filter);
  const nameOf = (image: Image) => pending[image.id] ?? image.name;
  const viewed = images.data?.find((image) => image.id === viewing);
  const doomed = images.data?.find((image) => image.id === deleting);

  return (
    <Stack>
      <Title order={2}>{t("images.gallery.title")}</Title>
      <UploadArea
        campaignId={campaignId}
        multiple
        onStart={() => setExisting(false)}
        onUploaded={(result) => {
          if (result.existing) setExisting(true);
        }}
      />
      {existing && (
        <Text size="sm" c="dimmed" role="status" data-testid="gallery-notice">
          {t("images.portrait.existing")}
        </Text>
      )}
      {renameError && (
        <Text size="sm" c="red" role="alert">
          {renameError}
        </Text>
      )}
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
      {images.data && images.data.length > 0 && (
        <>
          <TextInput
            label={t("images.dialog.filter")}
            value={filter}
            onChange={(event) => setFilter(event.currentTarget.value)}
            maw={320}
          />
          {shown.length === 0 && <Text c="dimmed">{t("images.noMatch")}</Text>}
          <SimpleGrid
            component="ul"
            cols={{ base: 2, sm: 4, lg: 6 }}
            spacing="md"
            aria-label={t("images.gallery.list")}
            data-testid="gallery-grid"
            style={{ listStyle: "none", margin: 0, padding: 0 }}
          >
            {shown.map((image) => (
              <li key={image.id}>
                <ImageCard
                  campaignId={campaignId}
                  image={image}
                  name={nameOf(image)}
                  onView={() => setViewing(image.id)}
                  onDelete={() => setDeleting(image.id)}
                  onRename={(name) => save(image, name)}
                />
              </li>
            ))}
          </SimpleGrid>
        </>
      )}
      {viewed && (
        <ImageViewer
          campaignId={campaignId}
          imageId={viewed.id}
          name={nameOf(viewed)}
          onClose={() => setViewing(null)}
        />
      )}
      {doomed && (
        <DeleteImageDialog
          campaignId={campaignId}
          image={doomed}
          name={nameOf(doomed)}
          onClose={() => setDeleting(null)}
        />
      )}
    </Stack>
  );
}
