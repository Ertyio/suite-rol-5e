// SPDX-License-Identifier: AGPL-3.0-or-later
import { Box, Button, FileButton, Stack, Text } from "@mantine/core";
import { useState, type DragEvent, type InputHTMLAttributes } from "react";
import { useTranslation } from "react-i18next";
import { parseProblem } from "../api/problems";
import type { components } from "../api/schema";
import { useUploadImage } from "./useImages";

type Uploaded = components["schemas"]["UploadedImageDto"];

interface Props {
  campaignId: string;
  /** Several files at once, each uploaded and checked on its own (the "Imágenes" section). */
  multiple?: boolean;
  /** Called once per uploaded file, with the image and whether it already was in the campaign (FR-003). */
  onUploaded: (result: Uploaded) => void;
  /** Called when a new pick or drop starts, before its files are sent (clears the caller's notices). */
  onStart?: () => void;
}

interface Failure {
  file: string;
  message: string;
}

/** "Subir imagen" and the area where files can be dropped (FR-002, FR-006); the messages are by status. */
export function UploadArea({ campaignId, multiple = false, onUploaded, onStart }: Props) {
  const { t } = useTranslation();
  const upload = useUploadImage(campaignId);
  const [failures, setFailures] = useState<Failure[]>([]);
  const [over, setOver] = useState(false);

  async function send(files: File[]) {
    setFailures([]);
    onStart?.();
    const chosen = multiple ? files : files.slice(0, 1);
    const failed: Failure[] = [];
    for (const file of chosen) {
      try {
        onUploaded(await upload(file));
      } catch (error) {
        const status = parseProblem(error).status;
        const key =
          status === 415
            ? "images.upload.unsupported"
            : status === 413
              ? "images.upload.tooLarge"
              : "images.upload.failed";
        failed.push({ file: file.name, message: t(key) });
      }
    }
    setFailures(failed);
  }

  function onDrop(event: DragEvent) {
    event.preventDefault();
    setOver(false);
    void send(Array.from(event.dataTransfer.files));
  }

  return (
    <Stack gap="xs">
      <Box
        data-testid="upload-area"
        onDragOver={(event) => {
          event.preventDefault();
          setOver(true);
        }}
        onDragLeave={() => setOver(false)}
        onDrop={onDrop}
        p="sm"
        style={{
          border: `2px dashed var(--mantine-color-${over ? "blue-6" : "gray-5"})`,
          borderRadius: 6,
          display: "flex",
          alignItems: "center",
          gap: 12,
          flexWrap: "wrap",
        }}
      >
        <FileButton
          accept="image/png,image/jpeg,image/webp"
          multiple={multiple}
          inputProps={{ "data-testid": "upload-input" } as InputHTMLAttributes<HTMLInputElement>}
          onChange={(picked) => {
            const files = Array.isArray(picked) ? picked : picked ? [picked] : [];
            if (files.length > 0) void send(files);
          }}
        >
          {(props) => <Button {...props}>{t("images.upload.button")}</Button>}
        </FileButton>
        <Text size="sm" c="dimmed">
          {t("images.upload.drop")}
        </Text>
      </Box>
      {failures.map((failure) => (
        <Text key={failure.file} size="sm" c="red" role="alert" data-testid="upload-error">
          {multiple ? `${failure.file}: ${failure.message}` : failure.message}
        </Text>
      ))}
    </Stack>
  );
}
