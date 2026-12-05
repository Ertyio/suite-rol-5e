// SPDX-License-Identifier: AGPL-3.0-or-later
import { Input } from "@mantine/core";
import { RichTextEditor as MantineRichTextEditor } from "@mantine/tiptap";
import { useEditor } from "@tiptap/react";
import { useEffect, useRef, useState, type FocusEvent, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { createRichTextExtensions, toStoredMarkdown } from "./richTextExtensions";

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
}: Props) {
  const { t } = useTranslation();
  // The last Markdown this editor emitted or received, to tell an outside change from an echo of its own.
  const synced = useRef(value);
  const callbacks = useRef({ onChange, onEscape });
  useEffect(() => {
    callbacks.current = { onChange, onEscape };
  });
  const [extensions] = useState(createRichTextExtensions);
  const name = ariaLabel ?? label;

  const editor = useEditor({
    extensions,
    content: value,
    contentType: "markdown",
    editorProps: {
      attributes: {
        role: "textbox",
        "aria-multiline": "true",
        ...(name ? { "aria-label": name } : {}),
      },
      handleKeyDown: (_view, event) => {
        if (event.key === "Escape") callbacks.current.onEscape?.();
        return false;
      },
    },
    onUpdate: ({ editor: current }) => {
      const markdown = toStoredMarkdown(current.getMarkdown());
      synced.current = markdown;
      callbacks.current.onChange(markdown);
    },
  });

  // An outside change (a saved value, `Escape`) replaces the content without counting as an edit.
  useEffect(() => {
    if (!editor || value === synced.current) return;
    synced.current = value;
    editor.commands.setContent(value, { contentType: "markdown", emitUpdate: false });
  }, [editor, value]);

  function handleBlur(event: FocusEvent<HTMLDivElement>) {
    if (event.relatedTarget instanceof Node && event.currentTarget.contains(event.relatedTarget)) {
      return; // focus moved to the toolbar, still inside the field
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
        styles={{ content: { minHeight: 96 } }}
      >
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
        <MantineRichTextEditor.Content />
      </MantineRichTextEditor>
    </Input.Wrapper>
  );
}
