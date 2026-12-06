// SPDX-License-Identifier: AGPL-3.0-or-later
import Mention from "@tiptap/extension-mention";
import { NodeSelection, Plugin, PluginKey, type EditorState } from "@tiptap/pm/state";
import { ReactRenderer } from "@tiptap/react";
import type { SuggestionProps } from "@tiptap/suggestion";
import { MentionList, type MentionItem, type MentionListHandle } from "./MentionList";
import { mentionMarkdownTokenizer, mentionToken } from "./mentionToken";

/** What the editor needs from its surroundings to suggest and to follow mentions. */
export interface MentionContext {
  /** The entities whose name starts like `query` (FR-001). */
  search: (query: string, signal: AbortSignal) => Promise<MentionItem[]>;
  /** Opens the sheet of a mentioned entity (FR-003). */
  open: (id: string) => void;
}

export const MentionSuggestionKey = new PluginKey("mentionSuggestion");

/** True while the `@` suggestion list is open in this editor. */
export function isSuggestionActive(view: { state: EditorState }): boolean {
  return Boolean(MentionSuggestionKey.getState(view.state)?.active);
}

/** The attribute that tells Mantine's modal not to close on the `Escape` that closes this list. */
const KEEP_MODAL = "data-mantine-stop-propagation";

function listProps(props: SuggestionProps<MentionItem, MentionItem>) {
  return {
    items: props.items,
    loading: props.loading,
    query: props.query,
    command: (item: MentionItem) => props.command(item),
  };
}

const LINK_STYLE =
  "color: var(--mantine-color-anchor); text-decoration: underline; cursor: pointer;";

/**
 * The `mention` node (spec 007 FR-002, FR-003). It is stored as `@[Name](entity:<uuid>)`, parsed before any link,
 * and shown as a link with the name as text. Without a `context` it still reads and writes tokens, but it does not
 * suggest nor open anything.
 */
export function createMention(context?: MentionContext) {
  return Mention.extend({
    markdownTokenizer: mentionMarkdownTokenizer,
    parseMarkdown: (token, helpers) =>
      helpers.createNode("mention", {
        id: token.attributes?.id as string,
        label: token.attributes?.label as string,
      }),
    renderMarkdown: (node) =>
      mentionToken(String(node.attrs?.id ?? ""), String(node.attrs?.label ?? "")),
    addProseMirrorPlugins() {
      const inherited = this.parent?.() ?? [];
      if (!context) return inherited;
      const follow = (id: string) => context.open(id);
      return [
        ...inherited,
        new Plugin({
          props: {
            handleDOMEvents: {
              click: (_view, event) => {
                const target = event.target instanceof Element ? event.target : null;
                const id = target?.closest("[data-mention-id]")?.getAttribute("data-mention-id");
                if (!id) return false;
                event.preventDefault();
                follow(id);
                return true;
              },
            },
            // `Enter` on a mention that is selected (the arrow keys select it) opens it, for keyboard use (NFR-006).
            handleKeyDown: (view, event) => {
              const selection = view.state.selection;
              if (
                event.key === "Enter" &&
                selection instanceof NodeSelection &&
                selection.node.type.name === "mention"
              ) {
                follow(String(selection.node.attrs.id));
                return true;
              }
              return false;
            },
          },
        }),
      ];
    },
  }).configure({
    renderText: ({ node }) => String(node.attrs.label ?? ""),
    renderHTML: ({ node, options }) => [
      "a",
      {
        ...options.HTMLAttributes,
        role: "link",
        tabindex: "0",
        "data-mention-id": String(node.attrs.id ?? ""),
        style: LINK_STYLE,
      },
      // A text child: the label is never parsed as HTML (NFR-007).
      String(node.attrs.label ?? ""),
    ],
    suggestion: context
      ? {
          pluginKey: MentionSuggestionKey,
          char: "@",
          minQueryLength: 1,
          debounce: 150,
          items: async ({ query, signal }) => {
            try {
              return await context.search(query, signal);
            } catch {
              return [];
            }
          },
          // The mention replaces the `@` and what was typed after it; nothing else is added.
          command: ({ editor, range, props }) => {
            editor
              .chain()
              .focus()
              .insertContentAt(range, {
                type: "mention",
                attrs: { id: (props as MentionItem).id, label: (props as MentionItem).name },
              })
              .run();
          },
          render: () => {
            let renderer: ReactRenderer<MentionListHandle> | null = null;
            let unmount: (() => void) | undefined;
            return {
              onStart: (props) => {
                renderer = new ReactRenderer(MentionList, {
                  props: listProps(props),
                  editor: props.editor,
                });
                unmount = props.mount(renderer.element);
                props.editor.view.dom.setAttribute(KEEP_MODAL, "true");
              },
              onUpdate: (props) => renderer?.updateProps(listProps(props)),
              onKeyDown: ({ event }) => renderer?.ref?.onKeyDown(event) ?? false,
              onExit: (props) => {
                unmount?.();
                renderer?.destroy();
                renderer = null;
                props.editor.view.dom.removeAttribute(KEEP_MODAL);
              },
            };
          },
        }
      : { allow: () => false },
  });
}
