import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import WorkspacesPage from "./WorkspacesPage";
import { api } from "../lib/api";

vi.mock("../lib/api", () => ({
  api: { listWorkspaces: vi.fn(), createWorkspace: vi.fn() },
  ApiError: class extends Error {},
}));

test("lists existing workspaces", async () => {
  vi.mocked(api.listWorkspaces).mockResolvedValue([{ id: "w1", owner: "carlos", name: "MES Argentina" }]);
  render(<MemoryRouter><WorkspacesPage /></MemoryRouter>);
  expect(await screen.findByText("MES Argentina")).toBeInTheDocument();
});

test("creates a workspace and shows it", async () => {
  vi.mocked(api.listWorkspaces).mockResolvedValue([]);
  vi.mocked(api.createWorkspace).mockResolvedValue({ id: "w2", owner: "carlos", name: "Nuevo" });
  render(<MemoryRouter><WorkspacesPage /></MemoryRouter>);

  await userEvent.type(screen.getByLabelText(/dueño/i), "carlos");
  await userEvent.type(screen.getByLabelText(/nombre/i), "Nuevo");
  await userEvent.click(screen.getByRole("button", { name: /crear workspace/i }));

  await waitFor(() => expect(api.createWorkspace).toHaveBeenCalledWith("carlos", "Nuevo"));
});

test("shows empty state inviting to create", async () => {
  vi.mocked(api.listWorkspaces).mockResolvedValue([]);
  render(<MemoryRouter><WorkspacesPage /></MemoryRouter>);
  expect(await screen.findByText(/todavía no hay workspaces/i)).toBeInTheDocument();
});
