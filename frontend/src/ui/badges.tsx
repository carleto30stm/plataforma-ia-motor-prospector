import type { Confidence, Priority } from "../lib/types";

const CONFIDENCE_LABEL: Record<Confidence, string> = { HIGH: "Alta", MEDIUM: "Media", LOW: "Baja" };
const CONFIDENCE_CLASS: Record<Confidence, string> = {
  HIGH: "bg-steel text-paper",
  MEDIUM: "bg-amber text-ink",
  LOW: "bg-mist text-ink",
};
const PRIORITY_LABEL: Record<Priority, string> = { HIGH: "ALTA", MEDIUM: "MEDIA", LOW: "BAJA" };

export function ConfidenceTag({ value }: { value: Confidence }) {
  return (
    <span className={`inline-block rounded px-2 py-0.5 text-xs font-semibold ${CONFIDENCE_CLASS[value]}`}>
      {CONFIDENCE_LABEL[value]}
    </span>
  );
}

export function PriorityTag({ value }: { value: Priority }) {
  return (
    <span className={`inline-block rounded px-2 py-0.5 text-xs font-semibold ${CONFIDENCE_CLASS[value]}`}>
      {PRIORITY_LABEL[value]}
    </span>
  );
}

export function ScoreNumber({ value, big = false }: { value: number; big?: boolean }) {
  return <span className={`font-display text-steel ${big ? "text-5xl" : "text-xl"}`}>{value}</span>;
}
