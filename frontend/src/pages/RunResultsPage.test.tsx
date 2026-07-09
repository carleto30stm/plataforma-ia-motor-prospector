import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import RunResultsPage from "./RunResultsPage";
import { api } from "../lib/api";
import type { ProspectAssessment, SavedProspect } from "../lib/types";

vi.mock("../lib/api", () => ({
  api: { getRun: vi.fn(), saveProspect: vi.fn(), listSavedProspects: vi.fn() },
  ApiError: class extends Error {},
}));

const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };

function assessment(name: string, location: string, score: number, priority: "HIGH" | "MEDIUM" | "LOW"): ProspectAssessment {
  return {
    company: { name, website: `${name}.com`, location },
    companyProfile: { companyName: name, attributes: [] },
    reasoning: { idealCustomerProfile: icp, companyProfile: { companyName: name, attributes: [] }, hypotheses: [], explanation: "" },
    affinity: { score, priority, confidence: "MEDIUM", contributions: [] },
  };
}

function savedProspectFor(name: string, website: string): SavedProspect {
  return {
    id: `sp-${name}`, workspaceId: "w1", createdAt: "2026-07-06T12:00:00Z",
    prospect: {
      company: { name, website, location: "" },
      affinity: { score: 91, priority: "HIGH", confidence: "MEDIUM", contributions: [] },
      reasoning: { idealCustomerProfile: icp, companyProfile: { companyName: name, attributes: [] }, hypotheses: [], explanation: "" },
      status: "SAVED",
    },
    outreachStrategy: null,
  };
}

function renderPage(alreadySaved: SavedProspect[] = []) {
  vi.mocked(api.getRun).mockResolvedValue({
    id: "r1", workspaceId: "w1", createdAt: "2026-07-06T12:00:00Z",
    result: {
      idealCustomerProfile: icp,
      assessments: [
        assessment("Metalurgica Sur", "Quilmes", 91, "HIGH"),
        assessment("Textil Norte", "Cordoba", 62, "MEDIUM"),
        assessment("Distribuidora Andina", "Mendoza", 31, "LOW"),
      ],
    },
  });
  vi.mocked(api.listSavedProspects).mockResolvedValue(alreadySaved);
  return render(
    <MemoryRouter initialEntries={["/w/w1/runs/r1"]}>
      <Routes>
        <Route path="/w/:wsId/runs/:runId" element={<RunResultsPage />} />
      </Routes>
    </MemoryRouter>,
  );
}

test("renders every company with score, priority and confidence labels", async () => {
  renderPage();
  expect(await screen.findByText("Metalurgica Sur")).toBeInTheDocument();
  expect(screen.getByText("91")).toBeInTheDocument();
  expect(screen.getByText("ALTA")).toBeInTheDocument();
  expect(screen.getAllByText("Media").length).toBeGreaterThan(0);
});

test("priority filter narrows the table", async () => {
  renderPage();
  await screen.findByText("Metalurgica Sur");
  await userEvent.selectOptions(screen.getByLabelText(/prioridad/i), "HIGH");
  expect(screen.getByText("Metalurgica Sur")).toBeInTheDocument();
  expect(screen.queryByText("Textil Norte")).not.toBeInTheDocument();
});

test("text search filters by name or location", async () => {
  renderPage();
  await screen.findByText("Metalurgica Sur");
  await userEvent.type(screen.getByPlaceholderText(/filtrar/i), "mendoza");
  expect(screen.getByText("Distribuidora Andina")).toBeInTheDocument();
  expect(screen.queryByText("Metalurgica Sur")).not.toBeInTheDocument();
});

test("Guardar saves the row's assessment and shows confirmation", async () => {
  vi.mocked(api.saveProspect).mockResolvedValue({
    id: "sp1", workspaceId: "w1", createdAt: "2026-07-06T12:00:00Z",
    prospect: { company: { name: "Metalurgica Sur", website: "x", location: "Quilmes" }, affinity: { score: 91, priority: "HIGH", confidence: "MEDIUM", contributions: [] }, reasoning: { idealCustomerProfile: icp, companyProfile: { companyName: "Metalurgica Sur", attributes: [] }, hypotheses: [], explanation: "" }, status: "SAVED" },
    outreachStrategy: null,
  });
  renderPage();
  await screen.findByText("Metalurgica Sur");

  const row = screen.getByText("Metalurgica Sur").closest("tr")!;
  await userEvent.click(within(row).getByRole("button", { name: /guardar/i }));

  expect(api.saveProspect).toHaveBeenCalledWith("w1", "r1", 0);
  expect(await within(row).findByText(/guardado/i)).toBeInTheDocument();
});

test("a company already saved in a previous session shows Guardado on load, no button", async () => {
  renderPage([savedProspectFor("Metalurgica Sur", "Metalurgica Sur.com")]);
  await screen.findByText("Metalurgica Sur");

  const row = screen.getByText("Metalurgica Sur").closest("tr")!;
  expect(await within(row).findByText(/guardado/i)).toBeInTheDocument();
  expect(within(row).queryByRole("button", { name: /guardar/i })).not.toBeInTheDocument();

  // Untouched rows are unaffected.
  const otherRow = screen.getByText("Textil Norte").closest("tr")!;
  expect(within(otherRow).getByRole("button", { name: /guardar/i })).toBeInTheDocument();
});

test("Guardar shows an error and stays retryable when the save fails", async () => {
  vi.mocked(api.saveProspect).mockRejectedValue(new (await import("../lib/api")).ApiError("El servidor respondió 500."));
  renderPage();
  await screen.findByText("Metalurgica Sur");

  const row = screen.getByText("Metalurgica Sur").closest("tr")!;
  await userEvent.click(within(row).getByRole("button", { name: /guardar/i }));

  expect(await screen.findByRole("alert")).toHaveTextContent("El servidor respondió 500.");
  expect(within(row).getByRole("button", { name: /guardar/i })).toBeEnabled();
});
