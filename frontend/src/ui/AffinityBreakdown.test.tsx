import { render, screen } from "@testing-library/react";
import AffinityBreakdown from "./AffinityBreakdown";

const affinity = {
  score: 84,
  priority: "HIGH" as const,
  confidence: "MEDIUM" as const,
  contributions: [
    { hypothesis: "Probablemente fabrica internamente", confidence: "HIGH" as const, points: 30, evidenceCount: 2 },
    { hypothesis: "Podría sufrir problemas de trazabilidad", confidence: "MEDIUM" as const, points: 24, evidenceCount: 1 },
  ],
};

test("shows the score as the sum of its contributions", () => {
  render(<AffinityBreakdown affinity={affinity} />);
  expect(screen.getByText("84")).toBeInTheDocument();
  expect(screen.getByText("= 30 + 24")).toBeInTheDocument();
  expect(screen.getByText("Probablemente fabrica internamente")).toBeInTheDocument();
  expect(screen.getByText("+30")).toBeInTheDocument();
  expect(screen.getByText(/2 evidencias/)).toBeInTheDocument();
});

test("never renders the score alone: empty contributions get an explicit note", () => {
  render(<AffinityBreakdown affinity={{ ...affinity, contributions: [] }} />);
  expect(screen.getByText(/sin contribuciones registradas/i)).toBeInTheDocument();
});
