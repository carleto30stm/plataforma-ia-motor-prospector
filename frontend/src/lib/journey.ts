import type { IdealCustomerProfile } from "./types";

export interface StoredDoc { name: string; content: string; }

const key = (wsId: string, suffix: string) => `prospector.${wsId}.${suffix}`;

export function loadDocs(wsId: string): StoredDoc[] {
  const raw = localStorage.getItem(key(wsId, "docs"));
  return raw ? (JSON.parse(raw) as StoredDoc[]) : [];
}
export function saveDocs(wsId: string, docs: StoredDoc[]): void {
  localStorage.setItem(key(wsId, "docs"), JSON.stringify(docs));
}
export function loadIcp(wsId: string): IdealCustomerProfile | null {
  const raw = localStorage.getItem(key(wsId, "icp"));
  return raw ? (JSON.parse(raw) as IdealCustomerProfile) : null;
}
export function saveIcp(wsId: string, icp: IdealCustomerProfile): void {
  localStorage.setItem(key(wsId, "icp"), JSON.stringify(icp));
}
export function isConfirmed(wsId: string): boolean {
  return localStorage.getItem(key(wsId, "confirmed")) === "true";
}
export function setConfirmed(wsId: string): void {
  localStorage.setItem(key(wsId, "confirmed"), "true");
}
