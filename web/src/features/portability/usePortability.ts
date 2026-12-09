// SPDX-License-Identifier: AGPL-3.0-or-later
import { useQueryClient } from "@tanstack/react-query";
import { $api } from "../../api/client";
import type { components } from "../../api/schema";

export type PackageIssue = components["schemas"]["PackageIssueDto"];
export type PackageReport = components["schemas"]["PackageReportDto"];
export type ImportedCampaign = components["schemas"]["ImportedCampaignDto"];

/** An answer that is not a success; `body` is the parsed Problem Details when there was one. */
export class PortabilityError extends Error {
  constructor(
    readonly status: number,
    readonly body: unknown,
  ) {
    super(`portability request failed with ${status}`);
  }
}

async function failure(response: Response): Promise<PortabilityError> {
  let body: unknown = null;
  try {
    body = await response.json();
  } catch {
    // Not JSON: the status alone is kept.
  }
  return new PortabilityError(response.status, body);
}

/** The file name of a `Content-Disposition` header (`filename*=UTF-8''…` first, then `filename="…"`), or null. */
export function downloadName(header: string | null): string | null {
  if (!header) return null;
  const extended = /filename\*\s*=\s*UTF-8''([^;]+)/i.exec(header);
  if (extended?.[1]) {
    try {
      return decodeURIComponent(extended[1].trim());
    } catch {
      // Falls through to the plain form.
    }
  }
  const plain =
    /filename\s*=\s*"((?:[^"\\]|\\.)*)"/i.exec(header) ?? /filename\s*=\s*([^;]+)/i.exec(header);
  return plain?.[1] ? plain[1].replace(/\\(.)/g, "$1").trim() : null;
}

function packageForm(file: File): FormData {
  const form = new FormData();
  form.append("file", file, file.name);
  return form;
}

const WARNINGS_KEY = ["import-warnings"] as const;

/** Export, check and import of a campaign package (plan 013 §2.8): plain `fetch` with a `FormData`, as the image upload. */
export function usePortability() {
  const queryClient = useQueryClient();

  /** Downloads the package of a campaign; resolves with the file name used. */
  async function exportCampaign(campaignId: string, campaignName: string): Promise<string> {
    const response = await fetch(`/api/campaigns/${campaignId}/export`);
    if (!response.ok) throw await failure(response);
    const name = downloadName(response.headers.get("Content-Disposition")) ?? `${campaignName}.zip`;
    const url = URL.createObjectURL(await response.blob());
    const link = document.createElement("a");
    link.href = url;
    link.download = name;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 0);
    return name;
  }

  async function checkPackage(file: File): Promise<PackageReport> {
    const response = await fetch("/api/campaigns/import/check", {
      method: "POST",
      body: packageForm(file),
    });
    if (!response.ok) throw await failure(response);
    return (await response.json()) as PackageReport;
  }

  async function importPackage(file: File): Promise<ImportedCampaign> {
    const response = await fetch("/api/campaigns/import", {
      method: "POST",
      body: packageForm(file),
    });
    if (!response.ok) throw await failure(response);
    const result = (await response.json()) as ImportedCampaign;
    await queryClient.invalidateQueries({
      queryKey: $api.queryOptions("get", "/api/campaigns").queryKey,
    });
    return result;
  }

  /** Keeps the warnings of an import for the dialog of the opened campaign. */
  function rememberWarnings(campaignId: string, warnings: PackageIssue[]) {
    queryClient.setQueryData([...WARNINGS_KEY, campaignId], warnings);
  }

  function takeWarnings(campaignId: string): PackageIssue[] {
    return queryClient.getQueryData<PackageIssue[]>([...WARNINGS_KEY, campaignId]) ?? [];
  }

  function forgetWarnings(campaignId: string) {
    queryClient.removeQueries({ queryKey: [...WARNINGS_KEY, campaignId] });
  }

  return {
    exportCampaign,
    checkPackage,
    importPackage,
    rememberWarnings,
    takeWarnings,
    forgetWarnings,
  };
}
