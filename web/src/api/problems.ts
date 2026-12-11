// SPDX-License-Identifier: AGPL-3.0-or-later
// One mapper from the Problem Details of the API (plan 004 §2.6) to i18n keys.

const PROBLEM_TYPE_PREFIX = "urn:suite-rol-5e:problem:";

const KNOWN_SLUGS = [
  "validation-failed",
  "duplicate-name",
  "campaign-name-taken",
  "campaign-newer-version",
  "location-cycle",
  "specialization-cycle",
  "deletion-not-confirmed",
  "not-found",
  "package-rejected",
  "payload-too-large",
] as const;

export interface ParsedProblem {
  /** Slug after `urn:suite-rol-5e:problem:`, or null when the error is not a known problem. */
  slug: string | null;
  status: number | null;
  /** Field name to error code, from the `errors` of `validation-failed`. */
  fields: Record<string, string>;
}

/** Reads the error value of a failed API call (the parsed problem body, or any thrown error). */
export function parseProblem(error: unknown): ParsedProblem {
  const result: ParsedProblem = { slug: null, status: null, fields: {} };
  if (typeof error !== "object" || error === null) return result;
  const body = error as { type?: unknown; status?: unknown; errors?: unknown };
  if (typeof body.status === "number") result.status = body.status;
  if (typeof body.type === "string" && body.type.startsWith(PROBLEM_TYPE_PREFIX)) {
    result.slug = body.type.slice(PROBLEM_TYPE_PREFIX.length);
  }
  if (Array.isArray(body.errors)) {
    for (const item of body.errors as { field?: unknown; code?: unknown }[]) {
      if (typeof item.field === "string" && typeof item.code === "string") {
        result.fields[item.field] = item.code;
      }
    }
  }
  return result;
}

/** i18n key of the message of a problem; unknown slugs fall back to `problems.unknown`. */
export function problemMessageKey(slug: string | null): string {
  return slug !== null && (KNOWN_SLUGS as readonly string[]).includes(slug)
    ? `problems.${slug}`
    : "problems.unknown";
}

/** i18n key of a field error code (`required`, `too-long`, ...); unknown codes get a generic text. */
export function fieldErrorKey(code: string): string {
  return ["required", "too-long"].includes(code) ? `fieldErrors.${code}` : "fieldErrors.invalid";
}
