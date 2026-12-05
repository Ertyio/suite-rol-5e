// SPDX-License-Identifier: AGPL-3.0-or-later
import { Combobox, Pill, PillsInput, useCombobox } from "@mantine/core";
import { useTranslation } from "react-i18next";

interface Props {
  types: string[];
  onChange: (types: string[]) => void;
  /** Text being typed. */
  search: string;
  onSearchChange: (search: string) => void;
  /** Types already used in the campaign that start with the typed text (FR-012). */
  suggestions: string[];
  error?: string;
}

/**
 * Free tags with suggestions for the types of an organization: a suggestion stays listed even when this organization
 * already has it; any new value is accepted with Enter.
 */
export function OrganizationTypesInput({
  types,
  onChange,
  search,
  onSearchChange,
  suggestions,
  error,
}: Props) {
  const { t } = useTranslation();
  const combobox = useCombobox({ onDropdownClose: () => combobox.resetSelectedOption() });

  function add(value: string) {
    const type = value.trim();
    if (type && !types.some((existing) => existing.toLowerCase() === type.toLowerCase())) {
      onChange([...types, type]);
    }
    onSearchChange("");
    combobox.closeDropdown();
  }

  return (
    <Combobox store={combobox} onOptionSubmit={add} withinPortal={false}>
      <Combobox.DropdownTarget>
        <PillsInput
          label={t("organizations.fields.types")}
          description={t("organizations.fields.typesHelp")}
          error={error}
        >
          <Pill.Group>
            {types.map((type) => (
              <Pill
                key={type}
                withRemoveButton
                removeButtonProps={{ "aria-label": t("organizations.fields.removeType", { type }) }}
                onRemove={() => onChange(types.filter((existing) => existing !== type))}
              >
                {type}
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
                    event.preventDefault();
                    if (combobox.getSelectedOptionIndex() === -1) add(search);
                  } else if (event.key === "Backspace" && search === "" && types.length > 0) {
                    onChange(types.slice(0, -1));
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
