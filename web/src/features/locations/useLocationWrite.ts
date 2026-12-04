// SPDX-License-Identifier: AGPL-3.0-or-later
import { useState } from "react";
import { useTranslation } from "react-i18next";
import { fieldErrorKey, parseProblem, problemMessageKey } from "../../api/problems";

export interface DuplicateMatch {
  id: string;
  name: string;
  disambiguator?: string | null;
}

export interface WriteState {
  /** Matches of a `duplicate-name` answer, while the dialog is open. */
  duplicate: DuplicateMatch[] | null;
  fieldErrors: Record<string, string>;
  message: string | null;
}

const EMPTY: WriteState = { duplicate: null, fieldErrors: {}, message: null };

/** Turns the failure of a location create/update into form state: field errors, duplicate dialog or a message. */
export function useLocationWrite() {
  const { t } = useTranslation();
  const [state, setState] = useState<WriteState>(EMPTY);

  function fail(error: unknown) {
    const problem = parseProblem(error);
    if (problem.slug === "duplicate-name") {
      const matches = (error as { matches?: DuplicateMatch[] }).matches ?? [];
      setState({ ...EMPTY, duplicate: matches });
    } else if (problem.slug === "validation-failed") {
      setState({
        ...EMPTY,
        fieldErrors: Object.fromEntries(
          Object.entries(problem.fields).map(([field, code]) => [field, t(fieldErrorKey(code))]),
        ),
      });
    } else {
      setState({ ...EMPTY, message: t(problemMessageKey(problem.slug)) });
    }
  }

  return { state, fail, reset: () => setState(EMPTY) };
}
