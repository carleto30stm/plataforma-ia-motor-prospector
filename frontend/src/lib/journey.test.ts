import { isConfirmed, loadDocs, loadIcp, saveDocs, saveIcp, setConfirmed } from "./journey";

beforeEach(() => localStorage.clear());

test("docs round-trip per workspace", () => {
  saveDocs("w1", [{ name: "a.md", content: "hola" }]);
  expect(loadDocs("w1")).toEqual([{ name: "a.md", content: "hola" }]);
  expect(loadDocs("w2")).toEqual([]);
});

test("icp round-trip and confirmation flag", () => {
  expect(loadIcp("w1")).toBeNull();
  const icp = { targetIndustries: [], buyerPersonas: [], painsAddressed: [], affinitySignals: [], targetLocations: [], companySize: null };
  saveIcp("w1", icp);
  expect(loadIcp("w1")).toEqual(icp);
  expect(isConfirmed("w1")).toBe(false);
  setConfirmed("w1");
  expect(isConfirmed("w1")).toBe(true);
});
