import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import { loadDocs } from "../lib/journey";
import type { RunSummary } from "../lib/types";

export default function RunsPage() {
  const { wsId } = useParams<{ wsId: string }>();
  const navigate = useNavigate();
  const [runs, setRuns] = useState<RunSummary[] | null>(null);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api.listRuns(wsId!).then(setRuns).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
  }, [wsId]);

  async function newRun() {
    setRunning(true);
    setError(null);
    try {
      const docs = loadDocs(wsId!).map((d) => ({ type: "MARKDOWN" as const, name: d.name, content: d.content }));
      const run = await api.runProspecting(wsId!, docs);
      navigate(`/w/${wsId}/runs/${run.id}`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setRunning(false);
    }
  }

  return (
    <section>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-display text-2xl">Prospección</h2>
        <button onClick={() => void newRun()} disabled={running} className="rounded bg-steel px-4 py-2 text-paper disabled:opacity-50">
          {running ? "Corriendo…" : "Nueva corrida"}
        </button>
      </div>

      {running && (
        <p className="mt-3 rounded border border-steel/30 bg-white p-3 text-sm" role="status">
          La plataforma está buscando empresas, investigándolas y razonando sobre cada una.
          Puede tardar varios minutos. No cierres esta pestaña.
        </p>
      )}
      {error && <p role="alert" className="mt-3 rounded border border-amber bg-amber/10 p-3 text-sm">{error}</p>}

      <ul className="mt-6 divide-y divide-mist rounded border border-mist bg-white">
        {runs?.length === 0 && !running && (
          <li className="p-4 text-ink/60">Todavía no hay corridas. Lanzá la primera con "Nueva corrida".</li>
        )}
        {runs?.map((run) => (
          <li key={run.id}>
            <Link to={`/w/${wsId}/runs/${run.id}`} className="flex justify-between p-4 hover:bg-paper">
              <span>{new Date(run.createdAt).toLocaleString("es-AR")}</span>
              <span className="text-ink/60">{run.assessments} empresas</span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
