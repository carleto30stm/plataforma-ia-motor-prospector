import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import UnderstandingPage from "./UnderstandingPage";
import { isConfirmed, saveIcp } from "../lib/journey";

beforeEach(() => localStorage.clear());

const icp = {
  targetIndustries: [{ name: "Manufactura de alimentos" }],
  buyerPersonas: [{ role: "Jefe de planta", description: "maneja la producción" }],
  painsAddressed: [{ description: "Trazabilidad manual" }],
  affinitySignals: ["tiene líneas de producción"],
  targetLocations: ["Argentina"],
  companySize: { minEmployees: 2, maxEmployees: 18 },
};

function renderPage() {
  return render(
    <MemoryRouter initialEntries={["/w/w1/understanding"]}>
      <Routes>
        <Route path="/w/:wsId/understanding" element={<UnderstandingPage />} />
        <Route path="/w/:wsId/runs" element={<p>pantalla prospección</p>} />
      </Routes>
    </MemoryRouter>,
  );
}

test("renders every ICP section including firmographics", () => {
  saveIcp("w1", icp);
  renderPage();
  expect(screen.getByText("Manufactura de alimentos")).toBeInTheDocument();
  expect(screen.getByText("Jefe de planta")).toBeInTheDocument();
  expect(screen.getByText("Trazabilidad manual")).toBeInTheDocument();
  expect(screen.getByText("tiene líneas de producción")).toBeInTheDocument();
  expect(screen.getByText("Argentina")).toBeInTheDocument();
  expect(screen.getByText(/2.*18 empleados/)).toBeInTheDocument();
});

test("confirm sets the flag and navigates to runs", async () => {
  saveIcp("w1", icp);
  renderPage();
  await userEvent.click(screen.getByRole("button", { name: /confirmar y prospectar/i }));
  expect(isConfirmed("w1")).toBe(true);
  expect(await screen.findByText("pantalla prospección")).toBeInTheDocument();
});

test("without ICP, directs back to knowledge", () => {
  renderPage();
  expect(screen.getByText(/analizá tu conocimiento primero/i)).toBeInTheDocument();
});
