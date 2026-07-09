import type { Evidence } from "../lib/types";

export default function EvidenceQuote({ evidence }: { evidence: Evidence }) {
  return (
    <blockquote className="font-mono text-sm text-steel">
      «{evidence.content}» — {evidence.source.ref} · {new Date(evidence.source.date).toLocaleDateString("es-AR")}
    </blockquote>
  );
}
