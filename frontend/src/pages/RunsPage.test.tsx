import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import RunsPage from "./RunsPage";
import { api } from "../lib/api";
import { saveDocs } from "../lib/journey";

vi.mock("../lib/api", () => ({ api: { listRuns: vi.fn(), runProspecting: vi.fn() }, ApiError: class extends Error {} }));
beforeEach(() => localStorage.clear());

const run = { id: "r1", workspaceId: "w1", createdAt: "2026-07-06T12:00:00Z", result: { idealCustomerProfile: {} as never, assessments: [] } };

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/w/w1/runs"]}>
      <Routes>
        <Route path="/w/:wsId/runs" element={<RunsPage />} />
        <Route path="/w/:wsId/runs/:runId" element={<p>pantalla resultados</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

test("lists previous runs with assessment count", async () => {
  vi.mocked(api.listRuns).mockResolvedValue([{ id: "r1", createdAt: "2026-07-06T12:00:00Z", assessments: 87 }]);
  renderPage();
  expect(await screen.findByText(/87 empresas/)).toBeInTheDocument();
});

test("new run posts stored docs and navigates to its results", async () => {
  vi.mocked(api.listRuns).mockResolvedValue([]);
  vi.mocked(api.runProspecting).mockResolvedValue(run);
  saveDocs("w1", [{ name: "a.md", content: "vendo un MES" }]);
  renderPage();

  await userEvent.click(await screen.findByRole("button", { name: /nueva corrida/i }));

  expect(await screen.findByText("pantalla resultados")).toBeInTheDocument();
  expect(api.runProspecting).toHaveBeenCalledWith("w1", [{ type: "MARKDOWN", name: "a.md", content: "vendo un MES" }]);
});

test("empty state directs to run the first prospecting", async () => {
  vi.mocked(api.listRuns).mockResolvedValue([]);
  renderPage();
  expect(await screen.findByText(/todavía no hay corridas/i)).toBeInTheDocument();
});
