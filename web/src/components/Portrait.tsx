// SPDX-License-Identifier: AGPL-3.0-or-later
import { Box } from "@mantine/core";

/** URL of the bytes of an image of the campaign (cacheable, plan 012 §2.4). */
export function imageUrl(campaignId: string, imageId: string): string {
  return `/api/campaigns/${encodeURIComponent(campaignId)}/images/${encodeURIComponent(imageId)}/content`;
}

interface Props {
  campaignId: string;
  imageId?: string | null;
  /** Side of the square, in px: 96 on sheets, 28 in lists, 20 in group rows (FR-005). */
  size: number;
}

/**
 * The portrait of an NPC or a PC as a square, centred and cropped without stretching (FR-005); without an image,
 * the dashed empty slot of spec 005. It is decorative: the control around it carries the accessible name.
 */
export function Portrait({ campaignId, imageId, size }: Props) {
  if (!imageId) {
    return (
      <Box
        aria-hidden="true"
        data-testid="portrait-slot"
        style={{
          width: size,
          height: size,
          flex: "none",
          borderRadius: 4,
          border: "1px dashed var(--mantine-color-gray-5)",
          background: "var(--mantine-color-gray-0)",
        }}
      />
    );
  }
  return (
    <Box
      aria-hidden="true"
      data-testid="portrait"
      style={{ width: size, height: size, flex: "none", borderRadius: 4, overflow: "hidden" }}
    >
      <img
        src={imageUrl(campaignId, imageId)}
        alt=""
        loading="lazy"
        decoding="async"
        data-testid="portrait-image"
        style={{ display: "block", width: "100%", height: "100%", objectFit: "cover" }}
      />
    </Box>
  );
}

/**
 * The 20 px portrait before the name of a row of a sheet's group, only when the item is an NPC or a PC (FR-005);
 * `type` is the item's type as the API names it ("NPC", "PC").
 */
export function RowPortrait({
  campaignId,
  type,
  imageId,
}: {
  campaignId: string;
  type: string;
  imageId?: string | null;
}) {
  if (type !== "NPC" && type !== "PC") return null;
  return (
    <span style={{ display: "inline-flex", verticalAlign: "middle", marginRight: 6, flex: "none" }}>
      <Portrait campaignId={campaignId} imageId={imageId} size={20} />
    </span>
  );
}
