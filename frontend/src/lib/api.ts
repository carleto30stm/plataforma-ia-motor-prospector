import type { DocumentInput, IdealCustomerProfile, ProspectingRun, RunSummary, SavedProspect, Workspace } from "./types";

export class ApiError extends Error {
  constructor(message: string, readonly status?: number) {
    super(message);
  }
}

const RUN_TIMEOUT_MS = 600_000; // la corrida usa LLM + búsqueda: minutos

async function request<T>(method: "GET" | "POST", url: string, body?: unknown, timeoutMs?: number): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, {
      method,
      headers: body === undefined ? undefined : { "Content-Type": "application/json" },
      body: body === undefined ? undefined : JSON.stringify(body),
      signal: timeoutMs === undefined ? undefined : AbortSignal.timeout(timeoutMs),
    });
  } catch (e) {
    throw new ApiError("No se pudo conectar con el servidor. ¿Está corriendo el backend?");
  }
  if (!response.ok) {
    throw new ApiError(`El servidor respondió ${response.status}. Probá de nuevo.`, response.status);
  }
  return (await response.json()) as T;
}

export const api = {
  listWorkspaces: () => request<Workspace[]>("GET", "/api/workspaces"),
  createWorkspace: (owner: string, name: string) =>
    request<Workspace>("POST", "/api/workspaces", { owner, name }),
  understand: (wsId: string, documents: DocumentInput[]) =>
    request<IdealCustomerProfile>("POST", `/api/workspaces/${wsId}/understand`, { documents }, RUN_TIMEOUT_MS),
  listRuns: (wsId: string) => request<RunSummary[]>("GET", `/api/workspaces/${wsId}/prospects`),
  getRun: (wsId: string, runId: string) =>
    request<ProspectingRun>("GET", `/api/workspaces/${wsId}/prospects/${runId}`),
  runProspecting: (wsId: string, documents: DocumentInput[]) =>
    request<ProspectingRun>("POST", `/api/workspaces/${wsId}/prospects`, { documents }, RUN_TIMEOUT_MS),
  saveProspect: (wsId: string, runId: string, index: number) =>
    request<SavedProspect>("POST", `/api/workspaces/${wsId}/runs/${runId}/companies/${index}/decision`),
  listSavedProspects: (wsId: string) => request<SavedProspect[]>("GET", `/api/workspaces/${wsId}/saved-prospects`),
  generateOutreach: (wsId: string, id: string) =>
    request<SavedProspect>("POST", `/api/workspaces/${wsId}/saved-prospects/${id}/outreach`),
};
