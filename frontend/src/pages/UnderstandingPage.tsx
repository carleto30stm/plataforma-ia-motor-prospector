import { Link, useNavigate, useParams } from "react-router-dom";
import { loadIcp, setConfirmed } from "../lib/journey";

function Block({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="rounded border border-mist bg-white p-4">
      <h3 className="text-xs font-semibold uppercase tracking-wide text-ink/60">{title}</h3>
      <div className="mt-2">{children}</div>
    </section>
  );
}

export default function UnderstandingPage() {
  const { wsId } = useParams<{ wsId: string }>();
  const navigate = useNavigate();
  const icp = loadIcp(wsId!);

  if (!icp) {
    return (
      <p>
        Analizá tu conocimiento primero. <Link to={`/w/${wsId}/knowledge`} className="text-steel underline">Ir a Conocimiento</Link>
      </p>
    );
  }

  return (
    <section className="max-w-3xl">
      <h2 className="font-display text-2xl">Entendimiento</h2>
      <p className="mt-1 text-ink/70">
        Esto es lo que la plataforma entendió de tu negocio. Revisalo: define qué empresas va a buscar y cómo va a razonar.
      </p>

      <div className="mt-6 grid gap-4 md:grid-cols-2">
        <Block title="Industrias objetivo">
          <ul>{icp.targetIndustries.map((i) => <li key={i.name}>{i.name}</li>)}</ul>
        </Block>
        <Block title="Buyer personas">
          <ul>{icp.buyerPersonas.map((p) => <li key={p.role}><b>{p.role}</b> — {p.description}</li>)}</ul>
        </Block>
        <Block title="Dolores que resolvés">
          <ul>{icp.painsAddressed.map((p) => <li key={p.description}>{p.description}</li>)}</ul>
        </Block>
        <Block title="Señales de afinidad">
          <ul>{icp.affinitySignals.map((s) => <li key={s}>{s}</li>)}</ul>
        </Block>
        <Block title="Geografía objetivo">
          {icp.targetLocations.length > 0 ? <ul>{icp.targetLocations.map((l) => <li key={l}>{l}</li>)}</ul> : <p className="text-ink/60">Sin especificar</p>}
        </Block>
        <Block title="Tamaño de empresa ideal">
          {icp.companySize ? <p>{icp.companySize.minEmployees} a {icp.companySize.maxEmployees} empleados</p> : <p className="text-ink/60">Sin especificar</p>}
        </Block>
      </div>

      <div className="mt-6 flex gap-3">
        <Link to={`/w/${wsId}/knowledge`} className="rounded border border-steel px-4 py-2 text-steel hover:bg-steel/5">
          Ajustar conocimiento
        </Link>
        <button
          onClick={() => { setConfirmed(wsId!); navigate(`/w/${wsId}/runs`); }}
          className="rounded bg-steel px-4 py-2 text-paper focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber"
        >
          Confirmar y prospectar
        </button>
      </div>
    </section>
  );
}
