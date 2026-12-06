// SPDX-License-Identifier: AGPL-3.0-or-later
import {
  Badge,
  CloseButton,
  Combobox,
  Group,
  Pill,
  PillsInput,
  Text,
  useCombobox,
} from "@mantine/core";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../api/client";
import { parseProblem } from "../api/problems";
import { useInvalidateWorld } from "./useInvalidateWorld";

interface Props {
  campaignId: string;
  /** Whose roles these are: the classes or trades are linked to it through its own routes. */
  owner: "npcs" | "player-characters";
  ownerId: string;
  roles: string[];
  onChange: (roles: string[]) => void;
  /** Text being typed. */
  search: string;
  onSearchChange: (search: string) => void;
  /** Roles already used in the campaign that start with the typed text (FR-012). */
  suggestions: string[];
  error?: string;
}

interface ClassRef {
  id: string;
  name: string;
}

/** Lower case without accents: how the API compares names. */
function key(text: string): string {
  return text
    .normalize("NFD")
    .replace(/\p{Diacritic}/gu, "")
    .toLowerCase()
    .trim();
}

const CLASS = "class:";
const CREATE = "create:";
const ROLE = "role:";

/**
 * Roles of a PC or NPC (spec 004 FR-012, spec 008 FR-005, FR-006): free tags with suggestions, plus the classes or
 * trades of the campaign. Class chips come first, carry a badge and open the class sheet; choosing a class or
 * "Crear clase u oficio «…»" links it at once, and removing its chip removes only the link. Unlike Mantine's
 * `TagsInput`, a suggestion stays listed even when the character already has it; any new free value is accepted
 * with Enter. Usable with the keyboard alone (NFR-006): arrows choose a suggestion, Enter accepts it, Backspace on
 * an empty field removes the last chip, and each class link and remove button is focusable.
 */
export function RolesInput({
  campaignId,
  owner,
  ownerId,
  roles,
  onChange,
  search,
  onSearchChange,
  suggestions,
  error,
}: Props) {
  const { t } = useTranslation();
  const combobox = useCombobox({ onDropdownClose: () => combobox.resetSelectedOption() });
  const invalidate = useInvalidateWorld();
  const [message, setMessage] = useState<string | null>(null);
  const isNpc = owner === "npcs";

  const allClasses = $api.useQuery("get", "/api/campaigns/{campaignId}/character-classes", {
    params: { path: { campaignId } },
  });
  const npcClasses = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/npcs/{npcId}/classes",
    { params: { path: { campaignId, npcId: ownerId } } },
    { enabled: isNpc },
  );
  const pcClasses = $api.useQuery(
    "get",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/classes",
    { params: { path: { campaignId, pcId: ownerId } } },
    { enabled: !isNpc },
  );
  const create = $api.useMutation("post", "/api/campaigns/{campaignId}/character-classes");
  const setNpc = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/npcs/{npcId}/classes/{classId}",
  );
  const setPc = $api.useMutation(
    "put",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/classes/{classId}",
  );
  const unsetNpc = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/npcs/{npcId}/classes/{classId}",
  );
  const unsetPc = $api.useMutation(
    "delete",
    "/api/campaigns/{campaignId}/player-characters/{pcId}/classes/{classId}",
  );

  const mine: ClassRef[] = (isNpc ? npcClasses.data : pcClasses.data) ?? [];
  const mineIds = new Set(mine.map((entry) => entry.id));
  const typed = key(search);
  const classOptions: ClassRef[] = (allClasses.data ?? []).filter(
    (entry) => typed !== "" && key(entry.name).includes(typed),
  );
  const exact = (allClasses.data ?? []).find((entry) => key(entry.name) === typed);
  const canCreate = search.trim() !== "" && !exact;

  async function write(action: () => Promise<unknown>) {
    setMessage(null);
    try {
      await action();
      await invalidate();
    } catch {
      setMessage(t("classes.roles.error"));
    }
  }

  const link = (classId: string) =>
    isNpc
      ? setNpc.mutateAsync({ params: { path: { campaignId, npcId: ownerId, classId } } })
      : setPc.mutateAsync({ params: { path: { campaignId, pcId: ownerId, classId } } });
  const unlink = (classId: string) =>
    isNpc
      ? unsetNpc.mutateAsync({ params: { path: { campaignId, npcId: ownerId, classId } } })
      : unsetPc.mutateAsync({ params: { path: { campaignId, pcId: ownerId, classId } } });

  function finish() {
    onSearchChange("");
    combobox.closeDropdown();
  }

  function addRole(value: string) {
    const role = value.trim();
    if (role && !roles.some((existing) => existing.toLowerCase() === role.toLowerCase())) {
      onChange([...roles, role]);
    }
    finish();
  }

  function addClass(classId: string) {
    finish();
    void write(() => link(classId));
  }

  function createClass(name: string) {
    finish();
    void write(async () => {
      try {
        const created = await create.mutateAsync({
          params: { path: { campaignId } },
          body: { name: name.trim() },
        });
        await link(created.id);
      } catch (failure) {
        // The list was stale and the class exists already: link that one.
        const matches = (failure as { matches?: ClassRef[] }).matches;
        if (parseProblem(failure).slug === "duplicate-name" && matches?.[0]) {
          await link(matches[0].id);
        } else {
          throw failure;
        }
      }
    });
  }

  function submit(value: string) {
    if (value.startsWith(CLASS)) addClass(value.slice(CLASS.length));
    else if (value.startsWith(CREATE)) createClass(value.slice(CREATE.length));
    else addRole(value.slice(ROLE.length));
  }

  const hasOptions = classOptions.length > 0 || canCreate || suggestions.length > 0;

  return (
    <Combobox store={combobox} onOptionSubmit={submit} withinPortal={false}>
      <Combobox.DropdownTarget>
        <PillsInput
          label={t("npcs.fields.roles")}
          description={t("npcs.fields.rolesHelp")}
          error={error ?? message ?? undefined}
        >
          <Pill.Group>
            {mine.map((entry) => (
              <Pill key={entry.id} data-testid="class-chip">
                <Group gap={4} wrap="nowrap" component="span">
                  <Badge size="xs" variant="light" color="indigo">
                    {t("classes.roles.badge")}
                  </Badge>
                  <Link
                    to="/campaigns/$campaignId/character-classes/{-$classId}"
                    params={{ campaignId, classId: entry.id }}
                    aria-label={t("classes.roles.open", { name: entry.name })}
                  >
                    {entry.name}
                  </Link>
                  {/* Unlike Mantine's own remove button, this one is reachable with Tab (NFR-006). */}
                  <CloseButton
                    size="xs"
                    aria-label={t("classes.roles.remove", { name: entry.name })}
                    onClick={() => void write(() => unlink(entry.id))}
                  />
                </Group>
              </Pill>
            ))}
            {roles.map((role) => (
              <Pill
                key={role}
                withRemoveButton
                removeButtonProps={{ "aria-label": t("npcs.fields.removeRole", { role }) }}
                onRemove={() => onChange(roles.filter((existing) => existing !== role))}
              >
                {role}
              </Pill>
            ))}
            <Combobox.EventsTarget>
              <PillsInput.Field
                value={search}
                onChange={(event) => {
                  onSearchChange(event.currentTarget.value);
                  combobox.openDropdown();
                }}
                onFocus={() => combobox.openDropdown()}
                onBlur={() => combobox.closeDropdown()}
                onKeyDown={(event) => {
                  if (event.key === "Enter" && search.trim() !== "") {
                    // Enter with a highlighted suggestion is handled by the combobox; otherwise add the text.
                    event.preventDefault();
                    if (combobox.getSelectedOptionIndex() === -1) {
                      if (!exact) addRole(search);
                      else if (!mineIds.has(exact.id)) addClass(exact.id);
                      else finish();
                    }
                  } else if (
                    event.key === "Backspace" &&
                    search === "" &&
                    (roles.length > 0 || mine.length > 0)
                  ) {
                    if (roles.length > 0) onChange(roles.slice(0, -1));
                    else {
                      const last = mine[mine.length - 1];
                      if (last) void write(() => unlink(last.id));
                    }
                  }
                }}
              />
            </Combobox.EventsTarget>
          </Pill.Group>
        </PillsInput>
      </Combobox.DropdownTarget>
      <Combobox.Dropdown hidden={!hasOptions}>
        <Combobox.Options>
          {classOptions.map((entry) => (
            <Combobox.Option
              key={CLASS + entry.id}
              value={CLASS + entry.id}
              disabled={mineIds.has(entry.id)}
            >
              <Group gap="xs" wrap="nowrap">
                <Badge size="xs" variant="light" color="indigo">
                  {t("classes.roles.badge")}
                </Badge>
                <Text span>{entry.name}</Text>
              </Group>
            </Combobox.Option>
          ))}
          {canCreate && (
            <Combobox.Option key="create" value={CREATE + search.trim()}>
              {t("classes.roles.create", { name: search.trim() })}
            </Combobox.Option>
          )}
          {suggestions.map((suggestion) => (
            <Combobox.Option key={ROLE + suggestion} value={ROLE + suggestion}>
              {suggestion}
            </Combobox.Option>
          ))}
        </Combobox.Options>
      </Combobox.Dropdown>
    </Combobox>
  );
}
