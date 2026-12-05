// SPDX-License-Identifier: AGPL-3.0-or-later
import { useCallback, useEffect, useRef, useState, type KeyboardEvent } from "react";

/** Runs the saves of one sheet one after another, so a blur during a save never overtakes it. */
export function useSaveQueue() {
  const chain = useRef<Promise<unknown>>(Promise.resolve());
  return useCallback(<T>(task: () => Promise<T>): Promise<T> => {
    const next = chain.current.then(task, task);
    chain.current = next.catch(() => undefined);
    return next;
  }, []);
}

interface Options {
  /** Last value known to be saved (for instance `npc.description ?? ""`). */
  saved: string;
  /** Saves the value; resolves to the value the server kept, or `null` when the save failed. */
  save: (value: string) => Promise<string | null>;
  /** Shared queue of the sheet (`useSaveQueue`). */
  queue: ReturnType<typeof useSaveQueue>;
  /** In a multi-line field `Enter` writes a new line instead of saving. */
  multiline?: boolean;
  /** Called when `Escape` restores the saved value (to clear the field's error). */
  onRestore?: () => void;
}

/**
 * Autosave of one text field (spec 004 §8 "Saving sheets"): saves on blur, or on `Enter` in a one-line field,
 * only if the value changed; `Escape` restores the saved value. The queued task reads the latest typed value
 * when it runs, so text typed during a save is not lost. A failed save keeps the typed value.
 * Spread `inputProps` on a Mantine `TextInput` / `Textarea`, or `editorProps` on the `RichTextEditor`.
 */
export function useAutosaveField({ saved, save, queue, multiline = false, onRestore }: Options) {
  const [value, setValueState] = useState(saved);
  const valueRef = useRef(saved);
  const savedRef = useRef(saved);

  const setValue = useCallback((next: string) => {
    valueRef.current = next;
    setValueState(next);
  }, []);

  // Adopt a new saved value (for instance after another field's save) unless the user is editing this field.
  useEffect(() => {
    if (valueRef.current === savedRef.current) setValue(saved);
    savedRef.current = saved;
  }, [saved, setValue]);

  const commit = useCallback(
    () =>
      queue(async () => {
        const sent = valueRef.current;
        if (sent === savedRef.current) return;
        const kept = await save(sent);
        if (kept === null) return;
        savedRef.current = kept;
        if (valueRef.current === sent) setValue(kept);
      }),
    [queue, save, setValue],
  );

  function restore() {
    setValue(savedRef.current);
    onRestore?.();
  }

  function onKeyDown(event: KeyboardEvent) {
    if (event.key === "Escape") {
      restore();
    } else if (event.key === "Enter" && !multiline) {
      event.preventDefault();
      void commit();
    }
  }

  return {
    value,
    setValue,
    /** Puts the saved value back (for instance when a duplicate-name dialog is cancelled). */
    reset: () => setValue(savedRef.current),
    /** Props of the `RichTextEditor`: same saving rules, with `Enter` always writing a new line. */
    editorProps: {
      value,
      onChange: setValue,
      onBlur: () => void commit(),
      onEscape: restore,
    },
    inputProps: {
      value,
      onChange: (event: { currentTarget: { value: string } }) =>
        setValue(event.currentTarget.value),
      onBlur: () => void commit(),
      onKeyDown,
    },
  };
}
