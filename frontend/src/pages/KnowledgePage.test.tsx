import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import KnowledgePage from "./KnowledgePage";
import { api } from "../lib/api";
import { loadDocs, saveDocs } from "../lib/journey";

vi.mock("../lib/api", () => ({ api: { understand: vi.fn() }, ApiError: class extends Error {} }));
beforeEach(() => localStorage.clear());

const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/w/w1/knowledge"]}>
      <Routes>
        <Route path="/w/:wsId/knowledge" element={<KnowledgePage />} />
        <Route path="/w/:wsId/understanding" element={<p>pantalla entendimiento</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

test("adds a document and persists it", async () => {
  renderPage();
  await userEvent.click(screen.getByRole("button", { name: /agregar documento/i }));
  await userEvent.type(screen.getByLabelText(/nombre del documento/i), "pains.md");
  await userEvent.type(screen.getByLabelText(/contenido/i), "les cuesta trazar lotes");
  await waitFor(() => expect(loadDocs("w1")).toEqual([{ name: "pains.md", content: "les cuesta trazar lotes" }]));
});

test("analyze sends docs, caches ICP and navigates", async () => {
  saveDocs("w1", [{ name: "a.md", content: "vendo un MES" }]);
  vi.mocked(api.understand).mockResolvedValue(icp);
  renderPage();

  await userEvent.click(screen.getByRole("button", { name: /analizar conocimiento/i }));

  await screen.findByText("pantalla entendimiento");
  expect(api.understand).toHaveBeenCalledWith("w1", [{ type: "MARKDOWN", name: "a.md", content: "vendo un MES" }]);
});

test("without documents, analyze is disabled and empty state directs", () => {
  renderPage();
  expect(screen.getByText(/subí o pegá los documentos/i)).toBeInTheDocument();
  expect(screen.getByRole("button", { name: /analizar conocimiento/i })).toBeDisabled();
});
