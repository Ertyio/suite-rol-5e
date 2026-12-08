// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Group, Menu, Stack, Text, TextInput, UnstyledButton } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { Fragment, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { imageUrl } from "../../components/Portrait";
import type { Image } from "../../components/useImages";

interface Props {
  campaignId: string;
  image: Image;
  /** The name to show: the saved one, or the one being saved. */
  name: string;
  onView: () => void;
  onDelete: () => void;
  /** Saves a new name; the card closes its field at once. */
  onRename: (name: string) => void;
}

/** One image of the gallery: thumbnail, name (editable in place), who uses it and its menu (FR-011 to FR-013). */
export function ImageCard({ campaignId, image, name, onView, onDelete, onRename }: Props) {
  const { t } = useTranslation();
  const [renaming, setRenaming] = useState(false);
  const trigger = useRef<HTMLButtonElement>(null);

  function finish(newName: string | null, refocus: boolean) {
    setRenaming(false);
    if (newName !== null) onRename(newName);
    // After Enter or Esc the field is gone: the menu button takes the focus so the keyboard keeps its place.
    if (refocus) requestAnimationFrame(() => trigger.current?.focus());
  }

  return (
    <Stack gap={4} data-testid="gallery-item" data-image-name={name}>
      <UnstyledButton
        type="button"
        onClick={onView}
        aria-label={t("images.gallery.view", { name })}
        style={{ display: "block", width: "100%", lineHeight: 0 }}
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
      </UnstyledButton>
      <Group gap={4} wrap="nowrap" justify="space-between" align="flex-start">
        {renaming ? (
          <RenameField current={name} onDone={finish} />
        ) : (
          <Text size="sm" fw={500} truncate data-testid="gallery-item-name" style={{ flex: 1 }}>
            {name}
          </Text>
        )}
        <Menu position="bottom-end" withinPortal>
          <Menu.Target>
            <ActionIcon
              ref={trigger}
              variant="subtle"
              color="gray"
              aria-label={t("images.gallery.menu", { name })}
            >
              {"⋮"}
            </ActionIcon>
          </Menu.Target>
          <Menu.Dropdown>
            <Menu.Item onClick={() => setRenaming(true)}>{t("images.gallery.rename")}</Menu.Item>
            <Menu.Item color="red" onClick={onDelete}>
              {t("images.gallery.delete")}
            </Menu.Item>
          </Menu.Dropdown>
        </Menu>
      </Group>
      <Text size="xs" c="dimmed" data-testid="gallery-item-users">
        {image.usedBy.length === 0 ? (
          t("images.gallery.unused")
        ) : (
          <>
            {t("images.gallery.usedBy")}{" "}
            {image.usedBy.map((user, index) => (
              <Fragment key={user.id}>
                {index > 0 && ", "}
                <Link
                  to={
                    user.type === "PC"
                      ? "/campaigns/$campaignId/player-characters/{-$pcId}"
                      : "/campaigns/$campaignId/npcs/{-$npcId}"
                  }
                  params={
                    user.type === "PC"
                      ? { campaignId, pcId: user.id }
                      : { campaignId, npcId: user.id }
                  }
                >
                  {user.name}
                </Link>
              </Fragment>
            ))}
          </>
        )}
      </Text>
    </Stack>
  );
}

interface FieldProps {
  current: string;
  /** `null` cancels; otherwise the trimmed, non-empty name to save (unchanged names are reported as `null`). */
  onDone: (name: string | null, refocus: boolean) => void;
}

/** The name as a text field: Enter or leaving saves, Esc cancels, an empty name keeps the field open (FR-012). */
function RenameField({ current, onDone }: FieldProps) {
  const { t } = useTranslation();
  const [value, setValue] = useState(current);
  const [error, setError] = useState(false);
  const done = useRef(false);
  const input = useRef<HTMLInputElement>(null);

  // Mantine returns the focus to the menu button as the menu closes; take it after that.
  useEffect(() => {
    const timer = setTimeout(() => {
      input.current?.focus();
      input.current?.select();
    }, 0);
    return () => clearTimeout(timer);
  }, []);

  function commit(refocus: boolean) {
    if (done.current) return;
    const trimmed = value.trim();
    if (trimmed === "") {
      setError(true);
      return;
    }
    done.current = true;
    onDone(trimmed === current ? null : trimmed, refocus);
  }

  return (
    <TextInput
      ref={input}
      size="xs"
      style={{ flex: 1 }}
      aria-label={t("images.gallery.renameField")}
      value={value}
      maxLength={120}
      error={error ? t("fieldErrors.required") : undefined}
      onChange={(event) => {
        setValue(event.currentTarget.value);
        setError(false);
      }}
      onBlur={() => commit(false)}
      onKeyDown={(event) => {
        if (event.key === "Enter") {
          event.preventDefault();
          commit(true);
        } else if (event.key === "Escape") {
          event.preventDefault();
          event.stopPropagation();
          done.current = true;
          onDone(null, true);
        }
      }}
    />
  );
}
