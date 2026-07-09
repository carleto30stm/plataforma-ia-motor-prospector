import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import AffinityBreakdown from "../ui/AffinityBreakdown";
import OutreachStrategyView from "../ui/OutreachStrategyView";
import type { SavedProspect } from "../lib/types";

export default function SavedProspectsPage() {
  const { wsId } = useParams<{ wsId: string }>();
  const [saved, setSaved] = useState<SavedProspect[] | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [generatingId, setGeneratingId] = useState<string | null>(null);
  const [generateError, setGenerateError] = useState<string | null>(null);

  useEffect(() => {
    api.listSavedProspects(wsId!).then(setSaved).catch((e) => setLoadError(e instanceof ApiError ? e.message : String(e)));
  }, [wsId]);

  async function generateOutreach(id: string) {
    setGeneratingId(id);
    setGenerateError(null);
    try {
      const updated = await api.generateOutreach(wsId!, id);
      setSaved((prev) => prev!.map((s) => (s.id === id ? updated : s)));
    } catch (e) {
      setGenerateError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setGeneratingId(null);
    }
  }

  if (loadError) return <p role="alert" className="rounded border border-amber bg-amber/10 p-3">{loadError}</p>;
  if (!saved) return <p role="status">Cargando guardados…</p>;

  return (
    <section>
      <h2 className="font-display text-2xl">Guardados</h2>
      <p className="mt-1 text-ink/70">
        Empresas que decidiste que vale la pena contactar. Generá la estrategia de primer contacto cuando estés listo.
      </p>

      {generateError && <p role="alert" className="mt-4 rounded border border-amber bg-amber/10 p-3 text-sm">{generateError}</p>}

      {saved.length === 0 && (
        <p className="mt-6 text-ink/60">
          Todavía no guardaste ninguna empresa. Volvé a{" "}
          <Link to={`/w/${wsId}/runs`} className="text-steel underline-offset-2 hover:underline">los resultados de una corrida</Link>{" "}
          y usá "Guardar".
        </p>
      )}

      <div className="mt-6 flex flex-col gap-4">
        {saved.map((s) => (
          <article key={s.id} className="rounded border border-mist bg-white p-4">
            <h3 className="font-display text-xl">{s.prospect.company.name}</h3>
            {s.prospect.company.location && <p className="text-sm text-ink/60">{s.prospect.company.location}</p>}

            <div className="mt-3">
              <AffinityBreakdown affinity={s.prospect.affinity} />
            </div>

            <div className="mt-3">
              {s.outreachStrategy ? (
                <OutreachStrategyView strategy={s.outreachStrategy} />
              ) : (
                <button
                  onClick={() => void generateOutreach(s.id)}
                  disabled={generatingId === s.id}
                  className="rounded bg-steel px-4 py-2 text-sm text-paper disabled:opacity-50"
                >
                  {generatingId === s.id ? "Generando…" : "Generar estrategia de contacto"}
                </button>
              )}
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
