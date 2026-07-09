import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { saveIcp, setConfirmed } from "../lib/journey";
import Sidebar from "./Sidebar";

beforeEach(() => localStorage.clear());

const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };

function renderSidebar() {
  return render(
    <MemoryRouter>
      <Sidebar wsId="w1" />
    </MemoryRouter>,
  );
}

test("without ICP, Entendimiento and Prospección are disabled", () => {
  renderSidebar();
  expect(screen.getByRole("link", { name: /conocimiento/i })).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /entendimiento/i })).not.toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /prospección/i })).not.toBeInTheDocument();
});

test("with ICP but unconfirmed, Prospección stays disabled", () => {
  saveIcp("w1", icp);
  renderSidebar();
  expect(screen.getByRole("link", { name: /entendimiento/i })).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: /prospección/i })).not.toBeInTheDocument();
});

test("confirmed unlocks Prospección and Guardados", () => {
  saveIcp("w1", icp);
  setConfirmed("w1");
  renderSidebar();
  expect(screen.getByRole("link", { name: /prospección/i })).toBeInTheDocument();
  expect(screen.getByRole("link", { name: /guardados/i })).toBeInTheDocument();
});

test("without confirmation, Guardados stays disabled", () => {
  saveIcp("w1", icp);
  renderSidebar();
  expect(screen.queryByRole("link", { name: /guardados/i })).not.toBeInTheDocument();
});
