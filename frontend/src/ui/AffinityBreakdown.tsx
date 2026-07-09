import type { Affinity } from "../lib/types";
import { ConfidenceTag, PriorityTag, ScoreNumber } from "./badges";

export default function AffinityBreakdown({ affinity }: { affinity: Affinity }) {
  return (
    <section className="rounded border border-mist bg-white p-4">
      <div className="flex flex-wrap items-baseline gap-3">
        <ScoreNumber value={affinity.score} big />
        {affinity.contributions.length > 0 && (
          <span className="text-ink/60">= {affinity.contributions.map((c) => c.points).join(" + ")}</span>
        )}
        <PriorityTag value={affinity.priority} />
        <ConfidenceTag value={affinity.confidence} />
      </div>
      <ul className="mt-4 flex flex-col gap-2">
        {affinity.contributions.length === 0 && (
          <li className="text-ink/60">Sin contribuciones registradas para este puntaje.</li>
        )}
        {affinity.contributions.map((c, i) => (
          <li key={i} className={`border-l-4 py-1 pl-3 ${c.confidence === "HIGH" ? "border-steel" : c.confidence === "MEDIUM" ? "border-amber" : "border-mist"}`}>
            <span className="font-display mr-2">+{c.points}</span>
            <span>{c.hypothesis}</span>
            <span className="ml-2 text-sm text-ink/60">
              <ConfidenceTag value={c.confidence} /> · {c.evidenceCount} {c.evidenceCount === 1 ? "evidencia" : "evidencias"}
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}
