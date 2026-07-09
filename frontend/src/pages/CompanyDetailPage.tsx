import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import AffinityBreakdown from "../ui/AffinityBreakdown";
import EvidenceQuote from "../ui/EvidenceQuote";
import { ConfidenceTag } from "../ui/badges";
import type { ProspectingRun } from "../lib/types";

export default function CompanyDetailPage() {
  const { wsId, runId, index } = useParams<{ wsId: string; runId: string; index: string }>();
  const [run, setRun] = useState<ProspectingRun | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api.getRun(wsId!, runId!).then(setRun).catch((e) => setError(e instanceof ApiError ? e.message : String(e)));
  }, [wsId, runId]);

  if (error) return <p role="alert" className="rounded border border-amber bg-amber/10 p-3">{error}</p>;
  if (!run) return <p role="status">Cargando expediente…</p>;

  const i = Number(index);
  const assessment = run.result.assessments[i];
  if (!assessment) return <p>No existe esa empresa en esta corrida. <Link className="text-steel underline" to={`/w/${wsId}/runs/${runId}`}>Volver a resultados</Link></p>;

  const { company, companyProfile, reasoning, affinity } = assessment;
  const total = run.result.assessments.length;

  return (
    <article className="max-w-3xl">
      <nav className="flex items-center justify-between text-sm">
        <Link to={`/w/${wsId}/runs/${runId}`} className="text-steel underline-offset-2 hover:underline">← Resultados</Link>
        <span className="flex gap-3">
          {i > 0 && <Link className="text-steel hover:underline" to={`/w/${wsId}/runs/${runId}/companies/${i - 1}`}>← Anterior</Link>}
          <span className="text-ink/50">{i + 1} de {total}</span>
          {i < total - 1 && <Link className="text-steel hover:underline" to={`/w/${wsId}/runs/${runId}/companies/${i + 1}`}>Siguiente →</Link>}
        </span>
      </nav>

      <header className="mt-4">
        <h2 className="font-display text-3xl">{company.name}</h2>
        <p className="text-ink/70">
          {company.website && <a href={company.website.startsWith("http") ? company.website : `https://${company.website}`} target="_blank" rel="noreferrer" className="break-all text-steel underline-offset-2 hover:underline">{company.website}</a>}
          {company.location && <span> · {company.location}</span>}
        </p>
      </header>

      <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Por qué este puntaje</h3>
      <div className="mt-2"><AffinityBreakdown affinity={affinity} /></div>

      <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Hipótesis y su evidencia</h3>
      <ul className="mt-2 flex flex-col gap-3">
        {reasoning.hypotheses.length === 0 && <li className="text-ink/60">El razonamiento no produjo hipótesis para esta empresa.</li>}
        {reasoning.hypotheses.map((h, j) => (
          <li key={j} className="rounded border border-mist bg-white p-4">
            <p><span className="font-semibold">{h.statement}</span> <ConfidenceTag value={h.confidence} /></p>
            <div className="mt-2 flex flex-col gap-1 border-l-2 border-mist pl-3">
              {h.evidence.length === 0 && <p className="text-sm text-ink/60">Sin evidencia directa: tratala como incertidumbre.</p>}
              {h.evidence.map((e, k) => <EvidenceQuote key={k} evidence={e} />)}
            </div>
          </li>
        ))}
      </ul>

      <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Perfil investigado</h3>
      <ul className="mt-2 flex flex-col gap-3">
        {companyProfile.attributes.length === 0 && <li className="text-ink/60">La investigación no encontró atributos estructurados.</li>}
        {companyProfile.attributes.map((attr, j) => (
          <li key={j} className="rounded border border-mist bg-white p-4">
            <p><span className="text-xs font-semibold uppercase text-ink/60">{attr.name}</span> — {attr.value}</p>
            <div className="mt-1 flex flex-col gap-1 pl-3">
              {attr.evidence.map((e, k) => <EvidenceQuote key={k} evidence={e} />)}
            </div>
          </li>
        ))}
      </ul>

      {reasoning.explanation && (
        <>
          <h3 className="mt-6 text-xs font-semibold uppercase tracking-wide text-ink/60">Explicación del razonamiento</h3>
          <p className="mt-2 rounded border border-mist bg-white p-4">{reasoning.explanation}</p>
        </>
      )}
    </article>
  );
}
