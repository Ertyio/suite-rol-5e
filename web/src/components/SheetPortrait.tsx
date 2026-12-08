// SPDX-License-Identifier: AGPL-3.0-or-later
import { Stack, Text, UnstyledButton } from "@mantine/core";
import { useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { ImageViewer } from "./ImageViewer";
import { Portrait } from "./Portrait";
import { PortraitDialog } from "./PortraitDialog";
import { usePortraitWrite, type PortraitKind } from "./useImages";
import { useInvalidateWorld } from "./useInvalidateWorld";

interface Props {
  campaignId: string;
  kind: PortraitKind;
  id: string;
  /** The name shown in the accessible names and in the title of the dialog. */
  name: string;
  /** The portrait the sheet's live data says it has. */
  portraitImageId?: string | null;
}

/**
 * The 96 px portrait of an NPC or a PC sheet (FR-005 to FR-010). Empty, it is a button that opens the portrait
 * dialog; with a portrait, a button that opens it enlarged with "Cambiar". A save in flight is shown at once and
 * dropped when the queries have been read again, so reopening the dialog meanwhile shows the portrait being saved.
 */
export function SheetPortrait({ campaignId, kind, id, name, portraitImageId }: Props) {
  const { t } = useTranslation();
  const write = usePortraitWrite(campaignId, kind, id);
  const invalidate = useInvalidateWorld();
  const [dialog, setDialog] = useState(false);
  const [viewer, setViewer] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [pending, setPending] = useState<{ imageId: string | null } | null>(null);
  const inFlight = useRef(0);
  const current = pending ? pending.imageId : (portraitImageId ?? null);

  async function save(action: () => Promise<void>, imageId: string | null) {
    setPending({ imageId });
    inFlight.current += 1;
    try {
      await action();
      await invalidate();
    } catch {
      setNotice(t("images.portrait.failed"));
    } finally {
      inFlight.current -= 1;
      if (inFlight.current === 0) setPending(null);
    }
  }

  return (
    <Stack gap={4} style={{ flex: "none", width: 96 }} data-testid="sheet-portrait">
      <UnstyledButton
        type="button"
        aria-label={t(current ? "images.portrait.view" : "images.portrait.set", { name })}
        onClick={() => {
          setNotice(null);
          if (current) setViewer(true);
          else setDialog(true);
        }}
        style={{ display: "block", lineHeight: 0 }}
      >
        <Portrait campaignId={campaignId} imageId={current} size={96} />
      </UnstyledButton>
      {notice && (
        <Text size="xs" c="dimmed" role="status" data-testid="portrait-notice">
          {notice}
        </Text>
      )}
      {viewer && current && (
        <ImageViewer
          campaignId={campaignId}
          imageId={current}
          name={name}
          onClose={() => setViewer(false)}
          onChange={() => {
            setViewer(false);
            setDialog(true);
          }}
        />
      )}
      {dialog && (
        <PortraitDialog
          campaignId={campaignId}
          name={name}
          portraitImageId={current}
          onClose={() => setDialog(false)}
          onPick={(image, existing) => {
            setDialog(false);
            setNotice(existing ? t("images.portrait.existing") : null);
            void save(() => write.set(image.id), image.id);
          }}
          onRemove={() => {
            setDialog(false);
            setNotice(null);
            void save(() => write.remove(), null);
          }}
        />
      )}
    </Stack>
  );
}
