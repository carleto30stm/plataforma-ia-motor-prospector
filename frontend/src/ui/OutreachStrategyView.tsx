import type { OutreachStrategy } from "../lib/types";

const CHANNEL_LABEL: Record<OutreachStrategy["channel"], string> = {
  EMAIL: "Correo",
  LINKEDIN: "LinkedIn",
  CALL: "Llamada",
  DEMO: "Demo",
};

export default function OutreachStrategyView({ strategy }: { strategy: OutreachStrategy }) {
  return (
    <div className="rounded border border-mist bg-white p-4">
      <p className="text-xs font-semibold uppercase tracking-wide text-ink/60">
        Canal sugerido: {CHANNEL_LABEL[strategy.channel]}
      </p>
      <p className="mt-2 whitespace-pre-wrap">{strategy.message}</p>
      {strategy.arguments.length > 0 && (
        <ul className="mt-3 flex flex-col gap-1">
          {strategy.arguments.map((argument, i) => (
            <li key={i} className="text-sm text-ink/80">✔ {argument}</li>
          ))}
        </ul>
      )}
    </div>
  );
}
