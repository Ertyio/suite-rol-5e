// SPDX-License-Identifier: AGPL-3.0-or-later
import { fireEvent, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { UploadArea } from "./UploadArea";
import { boceto, campaignId, elira, image, renderWithProviders } from "./imageTestUtils";

type Answer = "unsupported" | "tooLarge" | "existing" | "new";

/** An upload route that answers each POST with the next answer of the list (jsdom's File has no usable content). */
function stubUpload(...answers: Answer[]) {
  let posts = 0;
  vi.stubGlobal("fetch", async (request: Request) => {
    if (request.method !== "POST") return Response.json([]);
    const answer = answers[posts++] ?? "new";
    if (answer === "unsupported")
      return Response.json(
        { type: "urn:suite-rol-5e:problem:unsupported-media-type", status: 415, title: "x" },
        { status: 415 },
      );
    if (answer === "tooLarge")
      return Response.json(
        { type: "urn:suite-rol-5e:problem:payload-too-large", status: 413, title: "x" },
        { status: 413 },
      );
    if (answer === "existing")
      return Response.json({ image: image(elira, "elira"), existing: true }, { status: 200 });
    return Response.json({ image: image(boceto, "boceto"), existing: false }, { status: 201 });
  });
  return { posts: () => posts };
}

afterEach(() => vi.unstubAllGlobals());

const file = (name: string) => new File([name], name);

describe("UploadArea", () => {
  it("shows the button and the drop text (FR-006)", () => {
    stubUpload();
    renderWithProviders(<UploadArea campaignId={campaignId} onUploaded={() => undefined} />);
    expect(screen.getByRole("button", { name: "Subir imagen" })).toBeInTheDocument();
    expect(screen.getByText("o arrastra un fichero aquí")).toBeInTheDocument();
  });

  it("says the format is not supported on 415 and the limit on 413 (FR-002)", async () => {
    stubUpload("unsupported", "tooLarge");
    const onUploaded = vi.fn();
    renderWithProviders(<UploadArea campaignId={campaignId} onUploaded={onUploaded} />);
    const area = screen.getByTestId("upload-area");
    fireEvent.drop(area, { dataTransfer: { files: [file("mapa.pdf")] } });
    expect(
      await screen.findByText("Formato no admitido: usa PNG, JPEG o WebP"),
    ).toBeInTheDocument();
    fireEvent.drop(area, { dataTransfer: { files: [file("enorme.png")] } });
    expect(await screen.findByText("La imagen supera el límite de 10 MB")).toBeInTheDocument();
    expect(screen.queryByText("Formato no admitido: usa PNG, JPEG o WebP")).not.toBeInTheDocument();
    expect(onUploaded).not.toHaveBeenCalled();
  });

  it("reports an image already in the campaign with existing set (FR-003)", async () => {
    stubUpload("existing");
    const onUploaded = vi.fn();
    renderWithProviders(<UploadArea campaignId={campaignId} onUploaded={onUploaded} />);
    fireEvent.drop(screen.getByTestId("upload-area"), {
      dataTransfer: { files: [file("elira.webp")] },
    });
    await waitFor(() => expect(onUploaded).toHaveBeenCalledTimes(1));
    expect(onUploaded.mock.calls[0]?.[0]?.existing).toBe(true);
  });

  it("uploads only the first file when it is not multiple", async () => {
    const server = stubUpload();
    const onUploaded = vi.fn();
    renderWithProviders(<UploadArea campaignId={campaignId} onUploaded={onUploaded} />);
    fireEvent.drop(screen.getByTestId("upload-area"), {
      dataTransfer: { files: [file("a.png"), file("b.png")] },
    });
    await waitFor(() => expect(onUploaded).toHaveBeenCalledTimes(1));
    expect(server.posts()).toBe(1);
  });

  it("uploads every file of a multiple upload on its own and names the failed one", async () => {
    const server = stubUpload("new", "unsupported", "new");
    const onUploaded = vi.fn();
    renderWithProviders(<UploadArea campaignId={campaignId} multiple onUploaded={onUploaded} />);
    fireEvent.drop(screen.getByTestId("upload-area"), {
      dataTransfer: { files: [file("a.png"), file("mapa.pdf"), file("b.png")] },
    });
    await waitFor(() => expect(onUploaded).toHaveBeenCalledTimes(2));
    expect(server.posts()).toBe(3);
    expect(
      screen.getByText("mapa.pdf: Formato no admitido: usa PNG, JPEG o WebP"),
    ).toBeInTheDocument();
  });

  it("restricts the file picker to PNG, JPEG and WebP", () => {
    stubUpload();
    renderWithProviders(<UploadArea campaignId={campaignId} onUploaded={() => undefined} />);
    const input = screen.getByTestId("upload-input") as HTMLInputElement;
    expect(input.accept).toBe("image/png,image/jpeg,image/webp");
  });
});
