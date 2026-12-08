// SPDX-License-Identifier: AGPL-3.0-or-later
import { SimpleGrid, Text, UnstyledButton } from "@mantine/core";
import { imageUrl } from "./Portrait";
import type { Image } from "./useImages";

interface Props {
  campaignId: string;
  /** Already filtered, in the order to show (newest first, as the API returns them). */
  images: readonly Image[];
  /** Accessible name of the list. */
  label: string;
  onPick: (image: Image) => void;
}

/** The grid of images with their names; each one is a button, reachable with Tab and picked with Enter (NFR-006). */
export function ImageGrid({ campaignId, images, label, onPick }: Props) {
  return (
    <SimpleGrid
      component="ul"
      cols={{ base: 2, sm: 4 }}
      spacing="xs"
      aria-label={label}
      data-testid="image-grid"
      style={{ listStyle: "none", margin: 0, padding: 0 }}
    >
      {images.map((image) => (
        <li key={image.id}>
          <UnstyledButton
            type="button"
            onClick={() => onPick(image)}
            data-testid="image-grid-item"
            style={{ display: "block", width: "100%", textAlign: "center" }}
          >
            <img
              src={imageUrl(campaignId, image.id)}
              alt=""
              loading="lazy"
              decoding="async"
              style={{
                display: "block",
                width: "100%",
                aspectRatio: "1 / 1",
                objectFit: "cover",
                borderRadius: 4,
              }}
            />
            <Text size="xs" truncate>
              {image.name}
            </Text>
          </UnstyledButton>
        </li>
      ))}
    </SimpleGrid>
  );
}
