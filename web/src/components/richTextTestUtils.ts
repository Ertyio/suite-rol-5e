// SPDX-License-Identifier: AGPL-3.0-or-later
// Helpers for tests that drive the rich text editor in jsdom (no layout, no real typing into ProseMirror).

/** Gives ProseMirror the measuring APIs jsdom lacks. Call it once in `beforeAll`. */
export function stubEditorLayout() {
  const rect = { top: 0, bottom: 0, left: 0, right: 0, width: 0, height: 0, x: 0, y: 0 };
  document.elementFromPoint = () => null;
  Range.prototype.getClientRects = () => [] as unknown as DOMRectList;
  Range.prototype.getBoundingClientRect = () => rect as DOMRect;
  Element.prototype.getClientRects = () => [] as unknown as DOMRectList;
}

/** Focuses the editable area and selects all its text, so a toolbar button acts on it. */
export function selectAllText(element: HTMLElement) {
  element.focus();
  const range = document.createRange();
  range.selectNodeContents(element);
  const selection = window.getSelection();
  selection?.removeAllRanges();
  selection?.addRange(range);
  document.dispatchEvent(new Event("selectionchange"));
}
