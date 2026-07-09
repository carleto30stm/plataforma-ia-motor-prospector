import { NavLink } from "react-router-dom";
import { isConfirmed, loadIcp } from "../lib/journey";

interface Step { label: string; to: string; enabled: boolean; hint: string; }

export default function Sidebar({ wsId }: { wsId: string }) {
  const hasIcp = loadIcp(wsId) !== null;
  const confirmed = isConfirmed(wsId);
  const steps: Step[] = [
    { label: "① Conocimiento", to: `/w/${wsId}/knowledge`, enabled: true, hint: "" },
    { label: "② Entendimiento", to: `/w/${wsId}/understanding`, enabled: hasIcp, hint: "Analizá tu conocimiento primero" },
    { label: "③ Prospección", to: `/w/${wsId}/runs`, enabled: confirmed, hint: "Confirmá el entendimiento primero" },
    { label: "④ Guardados", to: `/w/${wsId}/saved-prospects`, enabled: confirmed, hint: "Confirmá el entendimiento primero" },
  ];
  return (
    <nav aria-label="Etapas" className="flex w-56 shrink-0 flex-col gap-1 bg-steel p-4 text-paper max-md:w-full max-md:flex-row max-md:overflow-x-auto">
      <NavLink to="/" className="font-display mb-4 block text-lg text-paper max-md:mb-0 max-md:mr-4">
        Prospector
      </NavLink>
      {steps.map((step) =>
        step.enabled ? (
          <NavLink
            key={step.to}
            to={step.to}
            className={({ isActive }) =>
              `rounded px-3 py-2 focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber ${isActive ? "bg-paper/15 font-semibold" : "hover:bg-paper/10"}`
            }
          >
            {step.label}
          </NavLink>
        ) : (
          <span key={step.to} title={step.hint} className="cursor-not-allowed rounded px-3 py-2 text-paper/45">
            {step.label} 🔒
          </span>
        ),
      )}
    </nav>
  );
}
