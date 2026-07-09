import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import SavedProspectsPage from "./SavedProspectsPage";
import { api } from "../lib/api";
import type { SavedProspect } from "../lib/types";

vi.mock("../lib/api", () => ({
  api: { listSavedProspects: vi.fn(), generateOutreach: vi.fn() },
  ApiError: class extends Error {},
}));

const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };

function savedProspect(name: string, outreachStrategy: SavedProspect["outreachStrategy"] = null): SavedProspect {
  return {
    id: `sp-${name}`,
    workspaceId: "w1",
    createdAt: "2026-07-06T12:00:00Z",
    prospect: {
      company: { name, website: `${name}.com`, location: "Quilmes" },
      affinity: {
        score: 84, priority: "HIGH", confidence: "HIGH",
        contributions: [{ hypothesis: "Fabrica internamente", confidence: "HIGH", points: 30, evidenceCount: 2 }],
      },
      reasoning: { idealCustomerProfile: icp, companyProfile: { companyName: name, attributes: [] }, hypotheses: [], explanation: "" },
      status: "SAVED",
    },
    outreachStrategy,
  };
}

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/w/w1/saved-prospects"]}>
      <Routes>
        <Route path="/w/:wsId/saved-prospects" element={<SavedProspectsPage />} />
      </Routes>
    </MemoryRouter>,
  );
}

test("renders every saved prospect with its affinity breakdown", async () => {
  vi.mocked(api.listSavedProspects).mockResolvedValue([savedProspect("Metalurgica Sur")]);
  renderPage();

  expect(await screen.findByText("Metalurgica Sur")).toBeInTheDocument();
  expect(screen.getByText("84")).toBeInTheDocument();
  expect(screen.getByText("Fabrica internamente")).toBeInTheDocument();
});

test("empty state directs the user back to results", async () => {
  vi.mocked(api.listSavedProspects).mockResolvedValue([]);
  renderPage();

  expect(await screen.findByText(/todavía no guardaste/i)).toBeInTheDocument();
});

test("shows the outreach strategy when already generated", async () => {
  vi.mocked(api.listSavedProspects).mockResolvedValue([
    savedProspect("Metalurgica Sur", { channel: "LINKEDIN", message: "Hola Metalurgica", arguments: ["Trazabilidad de lotes"] }),
  ]);
  renderPage();

  expect(await screen.findByText("Hola Metalurgica")).toBeInTheDocument();
  expect(screen.getByText(/Trazabilidad de lotes/)).toBeInTheDocument();
  expect(screen.queryByRole("button", { name: /generar estrategia/i })).not.toBeInTheDocument();
});

test("Generar estrategia calls the API and renders the result", async () => {
  vi.mocked(api.listSavedProspects).mockResolvedValue([savedProspect("Metalurgica Sur")]);
  vi.mocked(api.generateOutreach).mockResolvedValue(
    savedProspect("Metalurgica Sur", { channel: "EMAIL", message: "Buen día, notamos que...", arguments: [] }),
  );
  renderPage();
  const card = (await screen.findByText("Metalurgica Sur")).closest("article")!;

  await userEvent.click(within(card).getByRole("button", { name: /generar estrategia/i }));

  expect(api.generateOutreach).toHaveBeenCalledWith("w1", "sp-Metalurgica Sur");
  expect(await within(card).findByText("Buen día, notamos que...")).toBeInTheDocument();
});

test("a failed outreach generation shows an error and stays retryable", async () => {
  vi.mocked(api.listSavedProspects).mockResolvedValue([savedProspect("Metalurgica Sur")]);
  vi.mocked(api.generateOutreach).mockRejectedValue(new (await import("../lib/api")).ApiError("El servidor respondió 500."));
  renderPage();
  const card = (await screen.findByText("Metalurgica Sur")).closest("article")!;

  await userEvent.click(within(card).getByRole("button", { name: /generar estrategia/i }));

  expect(await screen.findByRole("alert")).toHaveTextContent("El servidor respondió 500.");
  expect(within(card).getByRole("button", { name: /generar estrategia/i })).toBeEnabled();
});
