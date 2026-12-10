// SPDX-License-Identifier: AGPL-3.0-or-later
import { Alert, Box, Button, FileButton, Group, Modal, Stack, Text, Title } from "@mantine/core";
import { useNavigate } from "@tanstack/react-router";
import { useState, type DragEvent, type InputHTMLAttributes } from "react";
import { useTranslation } from "react-i18next";
import { $api } from "../../api/client";
import { parseProblem, problemMessageKey } from "../../api/problems";
import { IssueList } from "./IssueList";
import {
  PortabilityError,
  usePortability,
  type PackageIssue,
  type PackageReport,
} from "./usePortability";

type Work = "check" | "import" | null;
type Outcome =
  | { kind: "checked"; report: PackageReport }
  | { kind: "refused"; errors: PackageIssue[]; message: string | null }
  | { kind: "failed"; message: string }
  | null;

/** The slug and the issues of a failed request, as the problem the server answered. */
function refusal(error: unknown): { errors: PackageIssue[]; slug: string | null } {
  const body = error instanceof PortabilityError ? error.body : null;
  const errors = (body as { errors?: unknown } | null)?.errors;
  return {
    errors: Array.isArray(errors) ? (errors as PackageIssue[]) : [],
    slug: parseProblem(body).slug,
  };
}

/** "Importar campaña": choose or drop a `.zip`, "Comprobar" it or "Importar" it (FR-013, FR-016, FR-017). */
export function ImportDialog({ onClose }: { onClose: () => void }) {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const open = $api.useMutation("post", "/api/campaigns/{campaignId}/open");
  const { checkPackage, importPackage, rememberWarnings } = usePortability();
  const [file, setFile] = useState<File | null>(null);
  const [work, setWork] = useState<Work>(null);
  const [outcome, setOutcome] = useState<Outcome>(null);
  const [over, setOver] = useState(false);

  function choose(picked: File | null | undefined) {
    if (!picked) return;
    setFile(picked);
    setOutcome(null);
  }

  function onDrop(event: DragEvent) {
    event.preventDefault();
    setOver(false);
    if (work === null) choose(event.dataTransfer.files[0]);
  }

  async function check() {
    if (!file) return;
    setWork("check");
    setOutcome(null);
    try {
      setOutcome({ kind: "checked", report: await checkPackage(file) });
    } catch (error) {
      const { errors, slug } = refusal(error);
      setOutcome(
        slug === "package-rejected" && errors.length > 0
          ? { kind: "refused", errors, message: null }
          : { kind: "failed", message: t(problemMessageKey(slug)) },
      );
    } finally {
      setWork(null);
    }
  }

  async function run() {
    if (!file) return;
    setWork("import");
    setOutcome(null);
    try {
      const imported = await importPackage(file);
      const campaignId = imported.campaign.id;
      rememberWarnings(campaignId, imported.warnings);
      try {
        await open.mutateAsync({ params: { path: { campaignId } } });
      } catch {
        // Opening only refreshes the "last used" order: the navigation goes on.
      }
      onClose();
      await navigate({ to: "/campaigns/$campaignId", params: { campaignId } });
    } catch (error) {
      const { errors, slug } = refusal(error);
      setOutcome({
        kind: "refused",
        errors,
        message: errors.length > 0 ? null : t(problemMessageKey(slug)),
      });
      setWork(null);
    }
  }

  const working = work !== null;
  return (
    <Modal
      opened
      onClose={working ? () => undefined : onClose}
      closeOnClickOutside={!working}
      closeOnEscape={!working}
      title={t("portability.import.title")}
      size="lg"
    >
      <Stack>
        <Box
          data-testid="import-drop-area"
          onDragOver={(event) => {
            event.preventDefault();
            setOver(true);
          }}
          onDragLeave={() => setOver(false)}
          onDrop={onDrop}
          p="sm"
          style={{
            border: `2px dashed var(--mantine-color-${over ? "blue-6" : "gray-5"})`,
            borderRadius: 6,
            display: "flex",
            alignItems: "center",
            gap: 12,
            flexWrap: "wrap",
          }}
        >
          <FileButton
            accept=".zip,application/zip"
            inputProps={{ "data-testid": "import-input" } as InputHTMLAttributes<HTMLInputElement>}
            onChange={choose}
          >
            {(props) => (
              <Button {...props} variant="default" disabled={working}>
                {t("portability.import.choose")}
              </Button>
            )}
          </FileButton>
          <Text size="sm" c="dimmed">
            {t("portability.import.drop")}
          </Text>
        </Box>
        {file && (
          <Text size="sm" data-testid="import-file-name">
            {file.name}
          </Text>
        )}
        {work && (
          <Text role="status" size="sm">
            {t(work === "import" ? "portability.import.importing" : "portability.import.checking")}
          </Text>
        )}
        {outcome?.kind === "checked" && (
          <Stack gap="xs" role="status">
            <Alert color={outcome.report.importable ? "green" : "red"}>
              {t(
                outcome.report.importable
                  ? "portability.import.importable"
                  : "portability.import.notImportable",
              )}
            </Alert>
            {outcome.report.errors.length > 0 && (
              <IssueList issues={outcome.report.errors} kind="errors" testId="import-errors" />
            )}
            {outcome.report.warnings.length > 0 && (
              <>
                <Title order={3} size="h5">
                  {t("portability.warnings")}
                </Title>
                <IssueList
                  issues={outcome.report.warnings}
                  kind="warnings"
                  testId="import-warnings-preview"
                />
              </>
            )}
          </Stack>
        )}
        {outcome?.kind === "refused" && (
          <Stack gap="xs" role="alert">
            <Alert color="red">{t("portability.import.nothingImported")}</Alert>
            {outcome.message && <Text size="sm">{outcome.message}</Text>}
            {outcome.errors.length > 0 && (
              <IssueList issues={outcome.errors} kind="errors" testId="import-errors" />
            )}
          </Stack>
        )}
        {outcome?.kind === "failed" && (
          <Alert color="red" role="alert">
            {outcome.message}
          </Alert>
        )}
        <Group justify="flex-end">
          <Button variant="default" disabled={!file || working} onClick={() => void check()}>
            {t("portability.import.check")}
          </Button>
          <Button disabled={!file || working} onClick={() => void run()}>
            {t("portability.import.run")}
          </Button>
        </Group>
      </Stack>
    </Modal>
  );
}
