// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Button, Group, Loader, Modal, Stack, Text } from "@mantine/core";
import { useQuery } from "@tanstack/react-query";
import { useEffect, useId, useRef, useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { parseProblem, problemMessageKey } from "../api/problems";
import type { LinkQuantity } from "./holdingApi";
import {
  draftOf,
  QuantityFields,
  readDraft,
  type QuantityDraft,
  type QuantityErrors,
} from "./QuantityFields";
import { useRestoreFocus } from "./useRestoreFocus";

interface FormProps {
  quantity?: string | null;
  unit?: string | null;
  /** Writes the link; a rejection with a 400 on `quantity` or `unit` is shown under that field. */
  onSave: (value: LinkQuantity) => Promise<void>;
  onClose: () => void;
}

function LinkQuantityForm({ quantity, unit, onSave, onClose }: FormProps) {
  const { t } = useTranslation();
  const [draft, setDraft] = useState<QuantityDraft>(draftOf(quantity, unit));
  const [errors, setErrors] = useState<QuantityErrors>({});
  const [message, setMessage] = useState<string | null>(null);
  const [pending, setPending] = useState(false);
  // The dialog may be closed before its save ends; the end of that save must not close a dialog opened later.
  const mounted = useRef(true);
  useEffect(() => {
    mounted.current = true;
    return () => {
      mounted.current = false;
    };
  }, []);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setMessage(null);
    const read = readDraft(draft);
    if ("errors" in read) {
      setErrors({
        ...(read.errors.quantity ? { quantity: t("holdings.errors.quantity") } : {}),
        ...(read.errors.unit ? { unit: t("holdings.errors.unit") } : {}),
      });
      return;
    }
    setErrors({});
    setPending(true);
    try {
      await onSave(read.value);
      if (mounted.current) onClose();
    } catch (error) {
      if (!mounted.current) return;
      setPending(false);
      const problem = parseProblem(error);
      if (
        problem.slug === "validation-failed" &&
        (problem.fields.quantity || problem.fields.unit)
      ) {
        setErrors({
          ...(problem.fields.quantity ? { quantity: t("holdings.errors.quantity") } : {}),
          ...(problem.fields.unit ? { unit: t("holdings.errors.unit") } : {}),
        });
      } else {
        setMessage(t(problemMessageKey(problem.slug)));
      }
    }
  }

  return (
    <form onSubmit={(event) => void submit(event)} noValidate>
      <Stack>
        {message && <Alert color="red">{message}</Alert>}
        <QuantityFields value={draft} onChange={setDraft} errors={errors} focusQuantity />
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            {t("holdings.cancel")}
          </Button>
          <Button type="submit" loading={pending}>
            {t("holdings.save")}
          </Button>
        </Group>
      </Stack>
    </form>
  );
}

interface DialogProps extends FormProps {
  /** "Tiene «…»", "Está en «…»" or "«…» está aquí". */
  title: string;
}

/**
 * The dialog that adds a "Tiene" or an "Está en" with its optional quantity and unit (spec 016 FR-015, FR-016); the
 * same one for every sheet. "Cancelar" writes nothing.
 */
export function LinkQuantityDialog({ title, ...form }: DialogProps) {
  useRestoreFocus();
  return (
    <Modal opened onClose={form.onClose} title={title}>
      <LinkQuantityForm {...form} />
    </Modal>
  );
}

interface EditProps extends Omit<FormProps, "quantity" | "unit"> {
  title: string;
  /** Reads the link as the server has it now: `null` when it no longer exists. */
  load: () => Promise<LinkQuantity | null>;
  /** Resolves when the writes the sheet started are over. */
  settled: () => Promise<unknown>;
}

/**
 * The same dialog filled in, for "Editar". It starts from a read made after it opened and after the writes the sheet
 * had pending, never from a list that may predate a save (a dialog closed before its save ended, then reopened).
 */
export function EditLinkQuantityDialog({ title, load, settled, onSave, onClose }: EditProps) {
  const { t } = useTranslation();
  useRestoreFocus();
  const [ready, setReady] = useState(false);
  useEffect(() => {
    let live = true;
    void settled().then(() => {
      if (live) setReady(true);
    });
    return () => {
      live = false;
    };
  }, [settled]);
  const nonce = useId();
  const query = useQuery({
    queryKey: ["link-quantity", nonce],
    queryFn: load,
    enabled: ready,
    staleTime: 0,
    gcTime: 0,
    retry: false,
  });
  const fresh = query.isFetchedAfterMount && query.data !== undefined;
  return (
    <Modal opened onClose={onClose} title={title}>
      {query.isError || query.data === null ? (
        <Stack>
          <Alert color="red">{t("holdings.loadError")}</Alert>
          <Group justify="flex-end">
            <Button variant="default" onClick={onClose}>
              {t("holdings.cancel")}
            </Button>
          </Group>
        </Stack>
      ) : fresh && query.data ? (
        <LinkQuantityForm
          quantity={query.data.quantity}
          unit={query.data.unit}
          onSave={onSave}
          onClose={onClose}
        />
      ) : (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("holdings.loading")}</Text>
        </Group>
      )}
    </Modal>
  );
}

interface ConfirmProps {
  title: string;
  onConfirm: () => void;
  onCancel: () => void;
}

/** The confirmation of "×" on a "Tiene" or an "Está en": the title names what goes (spec 016 FR-015). */
export function ConfirmRemoveDialog({ title, onConfirm, onCancel }: ConfirmProps) {
  const { t } = useTranslation();
  useRestoreFocus();
  return (
    <Modal opened onClose={onCancel} title={title}>
      <Group justify="flex-end">
        <Button variant="default" onClick={onCancel} data-autofocus>
          {t("holdings.cancel")}
        </Button>
        <Button color="red" onClick={onConfirm}>
          {t("holdings.confirmRemove")}
        </Button>
      </Group>
    </Modal>
  );
}
