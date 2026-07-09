import { FormEvent, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import type { Workspace } from "../lib/types";

export default function WorkspacesPage() {
  const [workspaces, setWorkspaces] = useState<Workspace[] | null>(null);
  const [owner, setOwner] = useState("");
  const [name, setName] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);

  const refresh = () => {
    api.listWorkspaces().then(setWorkspaces).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
  };
  useEffect(refresh, []);

  async function create(event: FormEvent) {
    event.preventDefault();
    setCreating(true);
    setError(null);
    try {
      await api.createWorkspace(owner.trim(), name.trim());
      setOwner("");
      setName("");
      refresh();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setCreating(false);
    }
  }

  return (
    <main className="mx-auto max-w-2xl p-6">
      <h1 className="font-display text-3xl">Prospector</h1>
      <p className="mt-1 text-ink/70">Cada workspace aísla el conocimiento y los resultados de un análisis.</p>

      <form onSubmit={create} className="mt-6 flex flex-wrap items-end gap-3 rounded border border-mist bg-white p-4">
        <label className="flex flex-col text-sm">
          Dueño
          <input value={owner} onChange={(e) => setOwner(e.target.value)} required className="mt-1 rounded border border-mist px-2 py-1" />
        </label>
        <label className="flex flex-col text-sm">
          Nombre
          <input value={name} onChange={(e) => setName(e.target.value)} required className="mt-1 rounded border border-mist px-2 py-1" />
        </label>
        <button disabled={creating} className="rounded bg-steel px-4 py-2 text-paper focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber disabled:opacity-50">
          {creating ? "Creando…" : "Crear workspace"}
        </button>
      </form>

      {error && <p role="alert" className="mt-4 rounded border border-amber bg-amber/10 p-3 text-sm">{error}</p>}

      <ul className="mt-6 divide-y divide-mist rounded border border-mist bg-white">
        {workspaces?.length === 0 && (
          <li className="p-4 text-ink/60">Todavía no hay workspaces. Creá el primero para empezar a cargar tu conocimiento.</li>
        )}
        {workspaces?.map((ws) => (
          <li key={ws.id}>
            <Link to={`/w/${ws.id}/knowledge`} className="block p-4 hover:bg-paper focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber">
              <span className="font-semibold">{ws.name}</span>
              <span className="ml-2 text-sm text-ink/60">{ws.owner}</span>
            </Link>
          </li>
        ))}
      </ul>
    </main>
  );
}
