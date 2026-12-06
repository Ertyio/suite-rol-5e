// SPDX-License-Identifier: AGPL-3.0-or-later
import { Input } from "@mantine/core";
import { RichTextEditor as MantineRichTextEditor } from "@mantine/tiptap";
import { useEditor, type Editor } from "@tiptap/react";
import { useCallback, useEffect, useRef, useState, type FocusEvent, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { isSuggestionActive } from "./mentionExtension";
import { MentionSource } from "./mentionSearch";
import { createRichTextExtensions, toStoredMarkdown } from "./richTextExtensions";
import { useOpenEntity } from "./useOpenEntity";

interface Props {
  /** Visible label; also the accessible name of the editable area. */
  label?: string;
  /** Accessible name when there is no visible label (for instance inside the secret part). */
  ariaLabel?: string;
  /** Markdown text. */
  value: string;
  /** Called with the new Markdown text after every edit, never when the text is only opened. */
  onChange: (markdown: string) => void;
  /** Called when focus leaves the editor and its toolbar. */
  onBlur?: () => void;
  /** Called when `Escape` is pressed inside the editor. */
  onEscape?: () => void;
  error?: ReactNode;
  /** The campaign whose entities `@` suggests; without it the field has no mention suggestions. */
  campaignId?: string;
  /** The entity whose sheet holds the field: it is never suggested for a mention of itself. */
  entityId?: string;
  /** Shows the text without toolbar and without editing; mentions still open their sheets (spec 008 FR-017). */
  readOnly?: boolean;
}

/**
 * Rich text field whose input and output are Markdown (spec 006 FR-014, FR-015). Raw HTML is shown as text and only
 * `http`, `https` and `mailto` links are links (NFR-007). It works as a controlled field like a `Textarea`: spread
 * `useAutosaveField(...).editorProps` on it.
 */
export function RichTextEditor({
  label,
  ariaLabel,
  value,
  onChange,
  onBlur,
  onEscape,
  error,
  campaignId,
  entityId,
  readOnly = false,
}: Props) {
  const { t } = useTranslation();
  // The last Markdown this editor emitted or received, to tell an outside change from an echo of its own.
  const synced = useRef(value);
  const callbacks = useRef({ onChange, onEscape });
  useEffect(() => {
    callbacks.current = { onChange, onEscape };
  });
  const open = useOpenEntity(campaignId);
  const [mention] = useState(() => new MentionSource({ campaignId, entityId, open }));
  useEffect(() => {
    mention.update({ campaignId, entityId, open });
  }, [mention, campaignId, entityId, open]);
  const [extensions] = useState(() =>
    createRichTextExtensions(campaignId ? mention.context : undefined),
  );
  const latest = useRef({ editor: null as Editor | null, value });
  const force = useRef(false);
  const deferred = useRef(false);
  const name = ariaLabel ?? label;

  const editor = useEditor({
    extensions,
    editable: !readOnly,
    content: value,
    contentType: "markdown",
    editorProps: {
      attributes: {
        role: "textbox",
        "aria-multiline": "true",
        ...(name ? { "aria-label": name } : {}),
      },
      handleKeyDown: (view, event) => {
        // `Escape` closes the open `@` list first (FR-002); only the next one restores the field.
        const restores = event.key === "Escape" && !isSuggestionActive(view);
        force.current = restores;
        if (restores) callbacks.current.onEscape?.();
        return false;
      },
    },
    onUpdate: ({ editor: current }) => {
      const markdown = toStoredMarkdown(current.getMarkdown());
      synced.current = markdown;
      callbacks.current.onChange(markdown);
    },
  });

  // An outside change (a saved value, `Escape`) replaces the content without counting as an edit. The canonical
  // text a save returns (current names of the mentions) never replaces what is being typed: while the field has
  // focus it waits for the blur (plan 007 §2.7).
  const applyOutsideValue = useCallback((next: string, current: Editor | null) => {
    if (!current || next === synced.current) return;
    if (current.isFocused && !force.current) {
      deferred.current = true;
      return;
    }
    force.current = false;
    deferred.current = false;
    synced.current = next;
    current.commands.setContent(next, { contentType: "markdown", emitUpdate: false });
  }, []);
  useEffect(() => {
    latest.current = { editor, value };
    applyOutsideValue(value, editor);
  }, [editor, value, applyOutsideValue]);

  function handleBlur(event: FocusEvent<HTMLDivElement>) {
    if (event.relatedTarget instanceof Node && event.currentTarget.contains(event.relatedTarget)) {
      return; // focus moved to the toolbar, still inside the field
    }
    // A canonical text that arrived while the field had focus is shown now.
    force.current = false;
    if (deferred.current) {
      const { editor: current, value: wanted } = latest.current;
      queueMicrotask(() => applyOutsideValue(wanted, current));
    }
    onBlur?.();
  }

  const labels = {
    boldControlLabel: t("richText.bold"),
    italicControlLabel: t("richText.italic"),
    h2ControlLabel: t("richText.h2"),
    h3ControlLabel: t("richText.h3"),
    bulletListControlLabel: t("richText.bulletList"),
    orderedListControlLabel: t("richText.orderedList"),
    linkControlLabel: t("richText.link"),
    unlinkControlLabel: t("richText.unlink"),
    linkEditorInputLabel: t("richText.linkAddress"),
    linkEditorSave: t("richText.linkSave"),
    linkEditorInputPlaceholder: "https://",
    linkEditorExternalLink: t("richText.linkExternal"),
    linkEditorInternalLink: t("richText.linkInternal"),
  };

  return (
    <Input.Wrapper label={label} labelElement="div" error={error} onBlur={handleBlur}>
      <MantineRichTextEditor
        editor={editor}
        labels={labels}
        styles={{ content: { minHeight: readOnly ? 0 : 96 } }}
      >
        {!readOnly && (
          <MantineRichTextEditor.Toolbar>
            <MantineRichTextEditor.ControlsGroup>
              <MantineRichTextEditor.H2 />
              <MantineRichTextEditor.H3 />
              <MantineRichTextEditor.Bold />
              <MantineRichTextEditor.Italic />
              <MantineRichTextEditor.BulletList />
              <MantineRichTextEditor.OrderedList />
              <MantineRichTextEditor.Link />
              <MantineRichTextEditor.Unlink />
            </MantineRichTextEditor.ControlsGroup>
          </MantineRichTextEditor.Toolbar>
        )}
        <MantineRichTextEditor.Content />
      </MantineRichTextEditor>
    </Input.Wrapper>
  );
}
