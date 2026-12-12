// SPDX-License-Identifier: AGPL-3.0-or-later
import { ActionIcon, Alert, Button, Group, Loader, Modal, Stack, Text } from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import { $api, apiClient } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { EntitySelect } from "../../components/EntitySelect";
import { SheetGroup } from "../../components/SheetGroup";
import { useInvalidateWorld } from "../../components/useInvalidateWorld";

interface Props {
  campaignId: string;
  classId: string;
}

type Side = "parents" | "children";

/** A removal waiting for its confirmation: `specialization` is the one that stops specializing `general`. */
interface Removal {
  specialization: { id: string; name: string };
  general: { id: string; name: string };
}

/**
 * The groups "Es especialización de" and "Especializaciones" (spec 014 FR-016): the parents and the specializations
 * of the class, each with "Añadir…" and "×" (after a confirmation that names the link). A class that would close a
 * cycle is offered disabled with its reason (FR-017); the server checks again when writing.
 */
export function ClassSpecializations({ campaignId, classId }: Props) {
  const { t } = useTranslation();
  const invalidate = useInvalidateWorld();
  const [adding, setAdding] = useState<Side | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [removal, setRemoval] = useState<Removal | null>(null);
  const [removing, setRemoving] = useState(false);
  const lineage = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/character-classes/{classId}/specializations",
    { params: { path: { campaignId, classId } } },
  );
  const classes = $api.useQuery("get", "/api/campaigns/{campaignId}/character-classes", {
    params: { path: { campaignId } },
  });
  const names = useMemo(
    () => new Map((classes.data ?? []).map((item) => [item.id, item.name] as const)),
    [classes.data],
  );
  const self = names.get(classId) ?? "";
  const data = lineage.data;

  // Adding a parent closes a cycle when it already descends from this class; adding a specialization, when this
  // class already descends from it.
  const parentReasons = useMemo(
    () =>
      Object.fromEntries(
        (data?.descendantIds ?? []).map((id) => [
          id,
          t("classes.specializations.cycleReason", {
            specialization: names.get(id) ?? "",
            general: self,
          }),
        ]),
      ),
    [data?.descendantIds, names, self, t],
  );
  const childReasons = useMemo(
    () =>
      Object.fromEntries(
        (data?.ancestorIds ?? []).map((id) => [
          id,
          t("classes.specializations.cycleReason", {
            specialization: self,
            general: names.get(id) ?? "",
          }),
        ]),
      ),
    [data?.ancestorIds, names, self, t],
  );

  /** Writes the link from `specializationId` to `generalId`; returns whether it was written. */
  async function write(specializationId: string, generalId: string, remove: boolean) {
    setMessage(null);
    const params = {
      params: { path: { campaignId, classId: specializationId, parentId: generalId } },
    };
    let result;
    try {
      result = remove
        ? await apiClient.DELETE(
            "/api/campaigns/{campaignId}/character-classes/{classId}/parents/{parentId}",
            params,
          )
        : await apiClient.PUT(
            "/api/campaigns/{campaignId}/character-classes/{classId}/parents/{parentId}",
            params,
          );
    } catch {
      // The request never got an answer (network error).
      setMessage(t(problemMessageKey(null)));
      return false;
    }
    await invalidate();
    if (!result.error) return true;
    const problem = parseProblem(result.error);
    const cycle = (result.error as { cycle?: { name: string }[] }).cycle;
    setMessage(
      problem.slug === "specialization-cycle" && cycle
        ? t("classes.specializations.cycle", { path: cycle.map((item) => item.name).join(" → ") })
        : t(problemMessageKey(problem.slug)),
    );
    return false;
  }

  async function confirmRemoval() {
    if (!removal) return;
    setRemoving(true);
    try {
      await write(removal.specialization.id, removal.general.id, true);
    } finally {
      setRemoving(false);
      setRemoval(null);
    }
  }

  function group(side: Side) {
    const items = side === "parents" ? (data?.parents ?? []) : (data?.specializations ?? []);
    const open = adding === side;
    const select = side === "parents" ? "parentSelect" : "childSelect";
    return (
      <SheetGroup
        id={`${classId}:${side}`}
        title={t(
          side === "parents"
            ? "classes.specializations.parentsTitle"
            : "classes.specializations.childrenTitle",
        )}
        kind="world"
        editable
        listTestId={side === "parents" ? "class-parents" : "class-specializations"}
        actions={
          !open && (
            <Button size="xs" variant="default" onClick={() => setAdding(side)}>
              {t("classes.specializations.add")}
            </Button>
          )
        }
        top={
          open && (
            <Group align="flex-end" wrap="nowrap">
              <div style={{ flex: 1 }}>
                <EntitySelect
                  campaignId={campaignId}
                  kind="CHARACTER_CLASS"
                  creatable={["CHARACTER_CLASS"]}
                  label={t(`classes.specializations.${select}`)}
                  placeholder={t("classes.specializations.placeholder")}
                  excludeIds={[classId, ...items.map((item) => item.id)]}
                  disabledReasons={side === "parents" ? parentReasons : childReasons}
                  focusOnMount
                  onChange={(otherId) => {
                    if (!otherId) return;
                    setAdding(null);
                    void (side === "parents"
                      ? write(classId, otherId, false)
                      : write(otherId, classId, false));
                  }}
                />
              </div>
              <Button variant="subtle" onClick={() => setAdding(null)}>
                {t("classes.specializations.cancel")}
              </Button>
            </Group>
          )
        }
        items={items.map((item) => (
          <Group gap="xs" wrap="nowrap" key={item.id}>
            <Link
              to="/campaigns/$campaignId/character-classes/{-$classId}"
              params={{ campaignId, classId: item.id }}
            >
              {item.name}
            </Link>
            <ActionIcon
              variant="subtle"
              color="red"
              size="sm"
              aria-label={t("classes.specializations.remove", { name: item.name })}
              onClick={() =>
                setRemoval(
                  side === "parents"
                    ? { specialization: { id: classId, name: self }, general: item }
                    : { specialization: item, general: { id: classId, name: self } },
                )
              }
            >
              {"×"}
            </ActionIcon>
          </Group>
        ))}
      />
    );
  }

  return (
    <>
      {message && <Alert color="red">{message}</Alert>}
      {lineage.isPending && (
        <Group role="status">
          <Loader size="sm" />
          <Text>{t("classes.specializations.loading")}</Text>
        </Group>
      )}
      {lineage.isError && <Alert color="red">{t("classes.specializations.error")}</Alert>}
      {data && (
        <>
          {group("parents")}
          {group("children")}
        </>
      )}
      {removal && (
        <Modal
          opened
          onClose={() => setRemoval(null)}
          title={t("classes.specializations.confirm.title")}
          size="sm"
        >
          <Stack>
            <Text>
              {t("classes.specializations.confirm.text", {
                specialization: removal.specialization.name,
                general: removal.general.name,
              })}
            </Text>
            <Group justify="flex-end">
              <Button variant="default" data-autofocus onClick={() => setRemoval(null)}>
                {t("classes.specializations.confirm.cancel")}
              </Button>
              <Button color="red" loading={removing} onClick={() => void confirmRemoval()}>
                {t("classes.specializations.confirm.submit")}
              </Button>
            </Group>
          </Stack>
        </Modal>
      )}
    </>
  );
}
