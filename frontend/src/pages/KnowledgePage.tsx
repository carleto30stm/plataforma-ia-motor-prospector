import { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { api, ApiError } from "../lib/api";
import { loadDocs, saveDocs, saveIcp, StoredDoc } from "../lib/journey";

export default function KnowledgePage() {
  const { wsId } = useParams<{ wsId: string }>();
  const navigate = useNavigate();
  const [docs, setDocs] = useState<StoredDoc[]>(() => loadDocs(wsId!));
  const [analyzing, setAnalyzing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  function update(next: StoredDoc[]) {
    setDocs(next);
    saveDocs(wsId!, next);
  }

  function updateDoc(index: number, patch: Partial<StoredDoc>) {
    update(docs.map((d, i) => (i === index ? { ...d, ...patch } : d)));
  }

  async function addFile(file: File) {
    update([...docs, { name: file.name, content: await file.text() }]);
  }

  async function analyze() {
    setAnalyzing(true);
    setError(null);
    try {
      const icp = await api.understand(
        wsId!,
        docs.map((d) => ({ type: "MARKDOWN" as const, name: d.name, content: d.content })),
      );
      saveIcp(wsId!, icp);
      navigate(`/w/${wsId}/understanding`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : String(e));
    } finally {
      setAnalyzing(false);
    }
  }

  const ready = docs.length > 0 && docs.every((d) => d.name.trim() && d.content.trim());

  return (
    <section>
      <h2 className="font-display text-2xl">Conocimiento</h2>
      <p className="mt-1 max-w-prose text-ink/70">
        Subí o pegá los documentos que describen tu negocio: qué vendés, qué problemas resuelve, a quién apunta
        (business, pain-points, casos de éxito…). La plataforma primero entiende; recién después busca.
      </p>

      <div className="mt-6 flex flex-col gap-4">
        {docs.map((doc, i) => (
          <div key={i} className="rounded border border-mist bg-white p-4">
            <div className="flex items-center gap-2">
              <label className="flex-1 text-sm">
                Nombre del documento
                <input value={doc.name} onChange={(e) => updateDoc(i, { name: e.target.value })} className="mt-1 w-full rounded border border-mist px-2 py-1" />
              </label>
              <button onClick={() => update(docs.filter((_, j) => j !== i))} aria-label={`Quitar ${doc.name || "documento"}`} className="self-end rounded border border-mist px-2 py-1 text-sm hover:bg-paper">
                Quitar
              </button>
            </div>
            <label className="mt-2 block text-sm">
              Contenido
              <textarea value={doc.content} onChange={(e) => updateDoc(i, { content: e.target.value })} rows={6} className="mt-1 w-full rounded border border-mist px-2 py-1 font-mono text-sm" />
            </label>
          </div>
        ))}
      </div>

      <div className="mt-4 flex flex-wrap gap-3">
        <button onClick={() => update([...docs, { name: "", content: "" }])} className="rounded border border-steel px-4 py-2 text-steel hover:bg-steel/5">
          Agregar documento
        </button>
        <label className="cursor-pointer rounded border border-steel px-4 py-2 text-steel hover:bg-steel/5">
          Subir archivo (.md, .txt)
          <input type="file" accept=".md,.txt,text/plain,text/markdown" className="sr-only"
                 onChange={(e) => e.target.files?.[0] && void addFile(e.target.files[0])} />
        </label>
        <button onClick={() => void analyze()} disabled={!ready || analyzing} className="rounded bg-steel px-4 py-2 text-paper disabled:opacity-50">
          {analyzing ? "Analizando…" : "Analizar conocimiento"}
        </button>
      </div>

      {analyzing && <p className="mt-3 text-sm text-ink/70">Esto puede tardar un rato: el sistema está leyendo y comprendiendo tus documentos.</p>}
      {error && <p role="alert" className="mt-3 rounded border border-amber bg-amber/10 p-3 text-sm">{error}</p>}
    </section>
  );
}
