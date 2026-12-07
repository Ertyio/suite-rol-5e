// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Alert,
  Button,
  Group,
  Loader,
  Modal,
  NativeSelect,
  Stack,
  Text,
  TextInput,
} from "@mantine/core";
import { useState, type FormEvent } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { refLabel } from "../../components/EntitySelect";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";
import { ATTITUDES } from "../npcs/npcDimensions";
import { putAttitude } from "./typedKinds";

type End = { id: string; name: string; disambiguator?: string | null };

const NOTE_LIMIT = 500;

interface Props {
  campaignId: string;
  npc: End;
  pc: End;
  /** Edits the attitude that exists; without it the dialog creates one and the value is required. */
  editing?: boolean;
  onClose: () => void;
  /** Called after the attitude was saved, so the dialog that opened this one can close too. */
  onSaved?: () => void;
}

/**
 * Value and note of an attitude of an NPC towards a PC (spec 010 FR-007, FR-008), with the texts of the NPC sheet
 * (spec 008). When editing, the attitude is read again after the dialog opened, so the form never starts from a
 * cached read that may predate a pending save.
 */
export function AttitudeDialog({ campaignId, npc, pc, editing = false, onClose, onSaved }: Props) {
  const { t } = useTranslation();
  const names = { npc: refLabel(npc), pc: refLabel(pc) };
  return (
    <Modal
      opened
      onClose={onClose}
      title={t(editing ? "relations.attitude.editTitle" : "relations.attitude.createTitle", names)}
      size="md"
    >
      {editing ? (
        <EditLoader campaignId={campaignId} npc={npc} pc={pc} onClose={onClose} onSaved={onSaved} />
      ) : (
        <AttitudeForm
          campaignId={campaignId}
          npc={npc}
          pc={pc}
          initial={{ value: "", note: "" }}
          onClose={onClose}
          onSaved={onSaved}
        />
      )}
    </Modal>
  );
}

function EditLoader({
  campaignId,
  npc,
  pc,
  onClose,
  onSaved,
}: Omit<Props, "editing"> & { onSaved?: () => void }) {
  const { t } = useTranslation();
  const query = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}/attitudes",
    { params: { path: { campaignId, npcId: npc.id } } },
    { gcTime: 0, staleTime: 0 },
  );
  if (query.isError) return <Alert color="red">{t("relations.attitude.loadError")}</Alert>;
  if (!query.isFetchedAfterMount || !query.data)
    return (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("relations.attitude.loading")}</Text>
      </Group>
    );
  const current = query.data.find((attitude) => attitude.pc.id === pc.id);
  return (
    <AttitudeForm
      campaignId={campaignId}
      npc={npc}
      pc={pc}
      initial={{ value: current?.value ?? "", note: current?.note ?? "" }}
      onClose={onClose}
      onSaved={onSaved}
    />
  );
}

function AttitudeForm({
  campaignId,
  npc,
  pc,
  initial,
  onClose,
  onSaved,
}: Omit<Props, "editing"> & { initial: { value: string; note: string } }) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [value, setValue] = useState(initial.value);
  const [note, setNote] = useState(initial.note);
  const [pending, setPending] = useState(false);
  const [failure, setFailure] = useState<string | null>(null);
  const canSave = value !== "" && !pending;

  async function save() {
    if (!canSave) return;
    setPending(true);
    setFailure(null);
    try {
      const { error } = await putAttitude(campaignId, npc.id, pc.id, value, note);
      if (error) throw error;
      await invalidate();
      onClose();
      onSaved?.();
    } catch (error) {
      setPending(false);
      setFailure(t(problemMessageKey(parseProblem(error).slug)));
    }
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    // The dialog is a portal inside the relation form: its submit must not reach that form.
    event.stopPropagation();
    void save();
  }

  return (
    <form onSubmit={onSubmit}>
      <Stack>
        {failure && <Alert color="red">{failure}</Alert>}
        <NativeSelect
          data-autofocus
          label={t("relations.attitude.value")}
          required
          value={value}
          onChange={(event) => setValue(event.currentTarget.value)}
          onKeyDown={(event) => {
            // A native select does not submit its form with Enter: keep the dialog usable with the keyboard alone.
            if (event.key === "Enter") {
              event.preventDefault();
              void save();
            }
          }}
          data={[
            { value: "", label: t("relations.attitude.choose") },
            ...ATTITUDES.map((attitude) => ({
              value: attitude,
              label: t(`npcs.attitudes.values.${attitude}`),
            })),
          ]}
        />
        <TextInput
          label={t("relations.attitude.note")}
          maxLength={NOTE_LIMIT}
          value={note}
          onChange={(event) => setNote(event.currentTarget.value)}
        />
        <Group justify="flex-end">
          <Button variant="default" onClick={onClose}>
            {t("relations.attitude.cancel")}
          </Button>
          <Button type="submit" disabled={!canSave} loading={pending}>
            {t("relations.attitude.save")}
          </Button>
        </Group>
      </Stack>
    </form>
  );
}
