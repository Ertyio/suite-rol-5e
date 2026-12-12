// SPDX-License-Identifier: AGPL-3.0-or-later
import { Input } from "@mantine/core";
import { RichTextEditor as MantineRichTextEditor, useRichTextEditorContext } from "@mantine/tiptap";
import { NodeSelection } from "@tiptap/pm/state";
import { useEditor, useEditorState, type Editor } from "@tiptap/react";
import { useCallback, useEffect, useRef, useState, type FocusEvent, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { isSuggestionActive } from "./mentionExtension";
import { MentionSource } from "./mentionSearch";
import { MentionTextDialog, type MentionTextResult } from "./MentionTextDialog";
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
  /** Shows the "Alias" action: only the "Descripción" and "Parte secreta" fields have it (spec 017 FR-001). */
  aliases?: boolean;
}

/** The mention the toolbar acts on: the one selected or next to the cursor (spec 017 FR-011). */
interface MentionTarget {
  pos: number;
  id: string;
  label: string;
}

function mentionTarget(editor: Editor): MentionTarget | null {
  const { selection } = editor.state;
  const found = (pos: number, node: { attrs: Record<string, unknown> }) => ({
    pos,
    id: String(node.attrs.id ?? ""),
    label: String(node.attrs.label ?? ""),
  });
  if (selection instanceof NodeSelection && selection.node.type.name === "mention")
    return found(selection.from, selection.node);
  if (!selection.empty) return null;
  const before = selection.$from.nodeBefore;
  if (before?.type.name === "mention") return found(selection.from - before.nodeSize, before);
  const after = selection.$from.nodeAfter;
  if (after?.type.name === "mention") return found(selection.from, after);
  return null;
}

/**
 * The "Alias" action is available for a non-blank selection inside one paragraph that holds no mention (FR-003) and
 * no link (review F1: the backend reads an alias span only without nested brackets).
 */
function canMarkAlias(editor: Editor): boolean {
  const { selection, doc, schema } = editor.state;
  if (selection.empty || selection instanceof NodeSelection) return false;
  if (!selection.$from.sameParent(selection.$to)) return false;
  const link = schema.marks.link;
  if (link && doc.rangeHasMark(selection.from, selection.to, link)) return false;
  let mention = false;
  doc.nodesBetween(selection.from, selection.to, (node) => {
    if (node.type.name === "mention") mention = true;
  });
  return !mention && doc.textBetween(selection.from, selection.to).trim() !== "";
}

interface ControlsProps {
  aliases: boolean;
  mentions: boolean;
  onMentionText: (target: MentionTarget) => void;
}

/** The actions of the toolbar that read the selection: "Alias" and "Texto de la mención". */
function EditorControls({ aliases, mentions, onMentionText }: ControlsProps) {
  const { t } = useTranslation();
  const { editor } = useRichTextEditorContext();
  const state = useEditorState({
    editor,
    selector: ({ editor: current }) =>
      current
        ? {
            aliasEnabled: canMarkAlias(current),
            aliasActive: current.isActive("alias"),
            target: mentionTarget(current),
          }
        : { aliasEnabled: false, aliasActive: false, target: null },
    equalityFn: (a, b) =>
      a !== null &&
      b !== null &&
      a.aliasEnabled === b.aliasEnabled &&
      a.aliasActive === b.aliasActive &&
      a.target?.pos === b.target?.pos &&
      a.target?.id === b.target?.id &&
      a.target?.label === b.target?.label,
  });
  if (!state || (!aliases && !mentions)) return null;
  return (
    <MantineRichTextEditor.ControlsGroup>
      {aliases && (
        <MantineRichTextEditor.Control
          aria-label={t("richText.alias.action")}
          title={t("richText.alias.action")}
          active={state.aliasActive}
          disabled={!state.aliasEnabled}
          w="auto"
          px="xs"
          onClick={() => editor?.chain().focus().toggleAlias().run()}
        >
          {t("richText.alias.action")}
        </MantineRichTextEditor.Control>
      )}
      {mentions && (
        <MantineRichTextEditor.Control
          aria-label={t("richText.mentionText.action")}
          title={t("richText.mentionText.action")}
          disabled={!state.target}
          w="auto"
          px="xs"
          onClick={() => state.target && onMentionText(state.target)}
        >
          {t("richText.mentionText.action")}
        </MantineRichTextEditor.Control>
      )}
    </MantineRichTextEditor.ControlsGroup>
  );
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
  aliases = false,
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
  const [editing, setEditing] = useState<MentionTarget | null>(null);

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

  /** Closes the dialog of a mention's text, applies its result and selects the mention again (FR-011). */
  function finishMentionText(result?: MentionTextResult) {
    const target = editing;
    setEditing(null);
    if (!editor || !target) return;
    window.setTimeout(() => {
      const at = (pos: number) => {
        const node = editor.state.doc.nodeAt(pos);
        return node?.type.name === "mention" && node.attrs.id === target.id ? node : null;
      };
      let pos = target.pos;
      if (!at(pos)) {
        // The text was replaced by a save while the dialog was open: find the mention again.
        let found = -1;
        editor.state.doc.descendants((node, position) => {
          if (found < 0 && node.type.name === "mention" && node.attrs.id === target.id)
            found = position;
        });
        pos = found;
      }
      const node = pos >= 0 ? at(pos) : null;
      const chain = editor.chain().focus();
      if (node && result)
        chain.command(({ tr }) => {
          tr.setNodeMarkup(pos, undefined, { ...node.attrs, ...result });
          return true;
        });
      if (node) chain.setNodeSelection(pos);
      chain.run();
    }, 0);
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
          <MantineRichTextEditor.Toolbar
            role="toolbar"
            aria-label={name ? t("richText.toolbar", { name }) : undefined}
          >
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
            <EditorControls
              aliases={aliases}
              mentions={Boolean(campaignId)}
              onMentionText={setEditing}
            />
          </MantineRichTextEditor.Toolbar>
        )}
        <MantineRichTextEditor.Content />
      </MantineRichTextEditor>
      {editing && campaignId && (
        <MentionTextDialog
          campaignId={campaignId}
          entityId={editing.id}
          label={editing.label}
          onSave={finishMentionText}
          onClose={() => finishMentionText()}
        />
      )}
    </Input.Wrapper>
  );
}
