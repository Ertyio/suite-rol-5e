// SPDX-License-Identifier: AGPL-3.0-or-later
import { Combobox, Pill, PillsInput, useCombobox } from "@mantine/core";
import { useTranslation } from "react-i18next";

interface Props {
  roles: string[];
  onChange: (roles: string[]) => void;
  /** Text being typed. */
  search: string;
  onSearchChange: (search: string) => void;
  /** Roles already used in the campaign that start with the typed text (FR-012). */
  suggestions: string[];
  error?: string;
}

/**
 * Free tags with suggestions. Unlike Mantine's `TagsInput`, a suggestion stays listed even when this NPC
 * already has it, so typing "mer" always shows what the campaign uses; any new value is accepted with Enter.
 */
export function RolesInput({ roles, onChange, search, onSearchChange, suggestions, error }: Props) {
  const { t } = useTranslation();
  const combobox = useCombobox({ onDropdownClose: () => combobox.resetSelectedOption() });

  function add(value: string) {
    const role = value.trim();
    if (role && !roles.some((existing) => existing.toLowerCase() === role.toLowerCase())) {
      onChange([...roles, role]);
    }
    onSearchChange("");
    combobox.closeDropdown();
  }

  return (
    <Combobox store={combobox} onOptionSubmit={add} withinPortal={false}>
      <Combobox.DropdownTarget>
        <PillsInput
          label={t("npcs.fields.roles")}
          description={t("npcs.fields.rolesHelp")}
          error={error}
        >
          <Pill.Group>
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
                    if (combobox.getSelectedOptionIndex() === -1) add(search);
                  } else if (event.key === "Backspace" && search === "" && roles.length > 0) {
                    onChange(roles.slice(0, -1));
                  }
                }}
              />
            </Combobox.EventsTarget>
          </Pill.Group>
        </PillsInput>
      </Combobox.DropdownTarget>
      <Combobox.Dropdown hidden={suggestions.length === 0}>
        <Combobox.Options>
          {suggestions.map((suggestion) => (
            <Combobox.Option key={suggestion} value={suggestion}>
              {suggestion}
            </Combobox.Option>
          ))}
        </Combobox.Options>
      </Combobox.Dropdown>
    </Combobox>
  );
}
