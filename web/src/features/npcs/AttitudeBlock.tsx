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
import { useQueryClient } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useRef, useState, type ReactElement } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import type { components } from "../../api/schema";
import { InactiveMark } from "../../components/InactiveMark";
import { Portrait } from "../../components/Portrait";
import { SheetGroup } from "../../components/SheetGroup";
import { useSaveQueue } from "../../components/useAutosaveField";
import { npcLabel } from "./npcLabel";
import { ATTITUDES } from "./npcDimensions";

type Pc = components["schemas"]["PlayerCharacterRefDto"];

const NOTE_LIMIT = 500;

interface Props {
  campaignId: string;
  npcId: string;
}

/**
 * "Actitud hacia los PJs" (FR-011): one row per PC of the campaign, active PCs first and inactive ones marked and
 * also editable. Choosing a value saves it at once; the note is saved on leaving the field, and only with a value
 * (FR-010). "Sin indicar" deletes the attitude and its note.
 */
export function AttitudeBlock({ campaignId, npcId }: Props) {
  const { t } = useTranslation();
  const pcs = $api.useQuery("get", "/api/campaigns/{campaignId}/player-characters", {
    params: { path: { campaignId } },
  });
  const attitudes = $api.useQuery("get", "/api/campaigns/{campaignId}/npcs/{npcId}/attitudes", {
    params: { path: { campaignId, npcId } },
  });

  const title = t("npcs.attitudes.title");
  let top;
  let items: ReactElement[] = [];
  // The rows copy the attitudes once, so they wait for a list read after opening the sheet: a cached one may
  // predate a save that ended after the sheet was closed.
  if (pcs.isPending || attitudes.isPending || !attitudes.isFetchedAfterMount) {
    top = (
      <Group role="status">
        <Loader size="sm" />
        <Text>{t("npcs.attitudes.loading")}</Text>
      </Group>
    );
  } else if (pcs.isError || attitudes.isError || !pcs.data || !attitudes.data) {
    top = <Alert color="red">{t("npcs.attitudes.error")}</Alert>;
  } else {
    // Without PCs the group is one line: no empty-state text (spec 011 FR-004).
    const byPc = new Map(attitudes.data.map((attitude) => [attitude.pc.id, attitude]));
    const ordered = [...pcs.data.filter((pc) => pc.active), ...pcs.data.filter((pc) => !pc.active)];
    items = ordered.map((pc) => (
      <AttitudeRow
        key={pc.id}
        campaignId={campaignId}
        npcId={npcId}
        pc={pc}
        value={byPc.get(pc.id)?.value ?? ""}
        note={byPc.get(pc.id)?.note ?? ""}
      />
    ));
  }

  return (
    <SheetGroup
      id={`${npcId}:attitudes`}
      title={title}
      kind="world"
      editable
      top={top}
      items={items}
      testId="attitude-block"
    />
  );
}

function AttitudeRow({
  campaignId,
  npcId,
  pc,
  value: initialValue,
  note: initialNote,
}: {
  campaignId: string;
  npcId: string;
  pc: Pc;
  value: string;
  note: string;
}) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const queue = useSaveQueue();
  // The row owns what the user typed; the server data only seeds it.
  const [value, setValue] = useState(initialValue);
  const [note, setNote] = useState(initialNote);
  const valueRef = useRef(initialValue);
  const noteRef = useRef(initialNote);
  const savedNote = useRef(initialNote);
  const [message, setMessage] = useState<string | null>(null);
  const [confirmingClear, setConfirmingClear] = useState(false);
  const put = $api.useMutation("put", "/api/campaigns/{campaignId}/npcs/{npcId}/attitudes/{pcId}");
  const remove = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/npcs/{npcId}/attitudes/{pcId}",
  );
  const params = { path: { campaignId, npcId, pcId: pc.id } };

  /** Writes the current value and note: a PUT with a value, a DELETE without one. */
  function save() {
    void queue(async () => {
      setMessage(null);
      try {
        if (valueRef.current === "") {
          await remove.mutateAsync({ params });
          noteRef.current = "";
          savedNote.current = "";
          setNote("");
        } else {
          const sentNote = noteRef.current;
          await put.mutateAsync({
            params,
            body: { value: valueRef.current, note: sentNote.trim() || null },
          });
          savedNote.current = sentNote;
        }
        // Both ends: the PC's sheet and this NPC's own list, which seeds the rows when the sheet is opened again.
        await queryClient.invalidateQueries({
          predicate: (query) =>
            query.queryKey[1] ===
              "/api/campaigns/{campaignId}/player-characters/{pcId}/attitudes" ||
            query.queryKey[1] === "/api/campaigns/{campaignId}/npcs/{npcId}/attitudes",
        });
      } catch (error) {
        setMessage(t(problemMessageKey(parseProblem(error).slug)));
      }
    });
  }

  function choose(next: string) {
    valueRef.current = next;
    setValue(next);
    save();
  }

  const name = npcLabel(pc);
  return (
    <Stack gap={4} data-testid="attitude-row">
      <Group gap="xs" align="flex-end" wrap="nowrap">
        <Group gap="xs" w={180} miw={120} wrap="nowrap" style={{ alignSelf: "center" }}>
          <Portrait campaignId={campaignId} imageId={pc.portraitImageId} size={20} />
          <Text fw={500} data-testid="attitude-pc">
            <Link
              to="/campaigns/$campaignId/player-characters/{-$pcId}"
              params={{ campaignId, pcId: pc.id }}
            >
              {name}
            </Link>
          </Text>
          {!pc.active && <InactiveMark />}
        </Group>
        <NativeSelect
          aria-label={t("npcs.attitudes.value", { name })}
          value={value}
          onChange={(event) => {
            const next = event.currentTarget.value;
            // "Sin indicar" would delete a note: ask first, and keep the value until it is confirmed (FR-011).
            if (next === "" && noteRef.current.trim() !== "") setConfirmingClear(true);
            else choose(next);
          }}
          data={[
            { value: "", label: t("npcs.unset") },
            ...ATTITUDES.map((attitude) => ({
              value: attitude,
              label: t(`npcs.attitudes.values.${attitude}`),
            })),
          ]}
        />
        <TextInput
          style={{ flex: 1 }}
          aria-label={t("npcs.attitudes.note", { name })}
          placeholder={t("npcs.attitudes.notePlaceholder")}
          maxLength={NOTE_LIMIT}
          value={note}
          onChange={(event) => {
            noteRef.current = event.currentTarget.value;
            setNote(event.currentTarget.value);
          }}
          onBlur={() => {
            // A note without a value is not saved (FR-010); it goes with the value once one is chosen.
            if (valueRef.current !== "" && noteRef.current !== savedNote.current) save();
          }}
          onKeyDown={(event) => {
            if (event.key === "Enter") {
              event.preventDefault();
              if (valueRef.current !== "" && noteRef.current !== savedNote.current) save();
            }
          }}
        />
      </Group>
      {message && <Alert color="red">{message}</Alert>}
      <Modal
        opened={confirmingClear}
        onClose={() => setConfirmingClear(false)}
        title={t("npcs.attitudes.clearTitle", { name })}
      >
        <Stack>
          <Text>{t("npcs.attitudes.clearText")}</Text>
          <Group justify="flex-end">
            <Button variant="default" onClick={() => setConfirmingClear(false)} data-autofocus>
              {t("npcs.attitudes.clearCancel")}
            </Button>
            <Button
              color="red"
              onClick={() => {
                setConfirmingClear(false);
                choose("");
              }}
            >
              {t("npcs.attitudes.clearConfirm")}
            </Button>
          </Group>
        </Stack>
      </Modal>
    </Stack>
  );
}
