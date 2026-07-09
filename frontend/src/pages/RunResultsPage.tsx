import { useEffect, useMemo, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import { ConfidenceTag, PriorityTag, ScoreNumber } from "../ui/badges";
import type { Company, ProspectingRun } from "../lib/types";

// Company has no stable id in the domain (see docs/domain-model.md); name+website is the
// same identity the backend relies on to describe a company, so it's what we match on too.
function companyKey(company: Company): string {
  return `${company.name}|${company.website}`;
}

// ponytail: render directo; virtualizar recién si >500 filas duele.
export default function RunResultsPage() {
  const { wsId, runId } = useParams<{ wsId: string; runId: string }>();
  const [run, setRun] = useState<ProspectingRun | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [priority, setPriority] = useState("ALL");
  const [confidence, setConfidence] = useState("ALL");
  const [query, setQuery] = useState("");
  const [savingIndex, setSavingIndex] = useState<number | null>(null);
  const [savedIndices, setSavedIndices] = useState<Set<number>>(new Set());
  const [alreadySavedKeys, setAlreadySavedKeys] = useState<Set<string>>(new Set());
  const [saveError, setSaveError] = useState<string | null>(null);

  useEffect(() => {
    api.getRun(wsId!, runId!).then(setRun).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
    // Best-effort: pre-marking rows already saved in a previous session is a convenience,
    // not the page's main job — a failure here shouldn't block viewing the results.
    api.listSavedProspects(wsId!)
      .then((saved) => setAlreadySavedKeys(new Set(saved.map((s) => companyKey(s.prospect.company)))))
      .catch(() => {});
  }, [wsId, runId]);

  async function save(index: number) {
    setSavingIndex(index);
    setSaveError(null);
    try {
      await api.saveProspect(wsId!, runId!, index);
      setSavedIndices((prev) => new Set(prev).add(index));
    } catch (e) {
      setSaveError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setSavingIndex(null);
    }
  }

  const rows = useMemo(() => {
    if (!run) return [];
    const q = query.trim().toLowerCase();
    return run.result.assessments
      .map((a, index) => ({ a, index }))
      .filter(({ a }) => priority === "ALL" || a.affinity.priority === priority)
      .filter(({ a }) => confidence === "ALL" || a.affinity.confidence === confidence)
      .filter(({ a }) => !q || a.company.name.toLowerCase().includes(q) || a.company.location.toLowerCase().includes(q));
  }, [run, priority, confidence, query]);

  if (error) return <p role="alert" className="rounded border border-amber bg-amber/10 p-3">{error}</p>;
  if (!run) return <p role="status">Cargando corrida…</p>;

  return (
    <section>
      <h2 className="font-display text-2xl">Resultados</h2>
      <p className="mt-1 text-ink/70">
        Corrida del {new Date(run.createdAt).toLocaleString("es-AR")} · {run.result.assessments.length} empresas,
        ordenadas por afinidad. Entrá a una empresa para ver por qué.
      </p>

      <div className="mt-4 flex flex-wrap gap-3">
        <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Filtrar por nombre o ubicación…" className="min-w-56 flex-1 rounded border border-mist px-3 py-1.5" />
        <label className="text-sm">
          Prioridad
          <select value={priority} onChange={(e) => setPriority(e.target.value)} className="ml-2 rounded border border-mist px-2 py-1.5">
            <option value="ALL">Todas</option><option value="HIGH">Alta</option><option value="MEDIUM">Media</option><option value="LOW">Baja</option>
          </select>
        </label>
        <label className="text-sm">
          Confianza
          <select value={confidence} onChange={(e) => setConfidence(e.target.value)} className="ml-2 rounded border border-mist px-2 py-1.5">
            <option value="ALL">Todas</option><option value="HIGH">Alta</option><option value="MEDIUM">Media</option><option value="LOW">Baja</option>
          </select>
        </label>
      </div>

      {saveError && <p role="alert" className="mt-4 rounded border border-amber bg-amber/10 p-3 text-sm">{saveError}</p>}

      <div className="mt-4 overflow-x-auto rounded border border-mist bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-paper">
            <tr>
              <th className="px-4 py-2">Afinidad</th>
              <th className="px-4 py-2">Empresa</th>
              <th className="px-4 py-2">Ubicación</th>
              <th className="px-4 py-2">Prioridad</th>
              <th className="px-4 py-2">Confianza</th>
              <th className="px-4 py-2">Acción</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 && (
              <tr><td colSpan={6} className="px-4 py-6 text-ink/60">Ninguna empresa coincide con los filtros.</td></tr>
            )}
            {rows.map(({ a, index }) => (
              <tr key={index} className="border-t border-mist hover:bg-paper/60">
                <td className="px-4 py-2"><ScoreNumber value={a.affinity.score} /></td>
                <td className="px-4 py-2">
                  <Link to={`/w/${wsId}/runs/${runId}/companies/${index}`} className="font-semibold text-steel underline-offset-2 hover:underline">
                    {a.company.name}
                  </Link>
                </td>
                <td className="px-4 py-2">{a.company.location || "—"}</td>
                <td className="px-4 py-2"><PriorityTag value={a.affinity.priority} /></td>
                <td className="px-4 py-2"><ConfidenceTag value={a.affinity.confidence} /></td>
                <td className="px-4 py-2">
                  {savedIndices.has(index) || alreadySavedKeys.has(companyKey(a.company)) ? (
                    <span className="text-sm font-semibold text-steel">Guardado ✓</span>
                  ) : (
                    <button
                      onClick={() => void save(index)}
                      disabled={savingIndex === index}
                      className="rounded border border-steel px-3 py-1 text-sm text-steel hover:bg-steel/5 disabled:opacity-50"
                    >
                      {savingIndex === index ? "Guardando…" : "Guardar"}
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
