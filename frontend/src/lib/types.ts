export type Confidence = "LOW" | "MEDIUM" | "HIGH";
export type Priority = "LOW" | "MEDIUM" | "HIGH";

export interface Workspace { id: string; owner: string; name: string; }
export interface DocumentInput { type: "MARKDOWN"; name: string; content: string; }

export interface Industry { name: string; }
export interface BuyerPersona { role: string; description: string; }
export interface Pain { description: string; }
export interface CompanySizeRange { minEmployees: number; maxEmployees: number; }
export interface IdealCustomerProfile {
  targetIndustries: Industry[];
  buyerPersonas: BuyerPersona[];
  painsAddressed: Pain[];
  affinitySignals: string[];
  targetLocations: string[];
  companySize: CompanySizeRange | null;
}

export interface SourceRef { kind: string; ref: string; date: string; }
export interface Evidence { content: string; source: SourceRef; }
export interface Company { name: string; website: string; location: string; }
export interface CompanyAttribute { name: string; value: string; evidence: Evidence[]; }
export interface CompanyProfile { companyName: string; attributes: CompanyAttribute[]; }
export interface Hypothesis { statement: string; confidence: Confidence; evidence: Evidence[]; }
export interface ReasoningSession {
  idealCustomerProfile: IdealCustomerProfile;
  companyProfile: CompanyProfile;
  hypotheses: Hypothesis[];
  explanation: string;
}
export interface ScoreContribution {
  hypothesis: string; confidence: Confidence; points: number; evidenceCount: number;
}
export interface Affinity {
  score: number; priority: Priority; confidence: Confidence; contributions: ScoreContribution[];
}
export interface ProspectAssessment {
  company: Company; companyProfile: CompanyProfile; reasoning: ReasoningSession; affinity: Affinity;
}
export interface ProspectingResult {
  idealCustomerProfile: IdealCustomerProfile; assessments: ProspectAssessment[];
}
export interface ProspectingRun {
  id: string; workspaceId: string; createdAt: string; result: ProspectingResult;
}
export interface RunSummary { id: string; createdAt: string; assessments: number; }

export type ProspectStatus = "NEW" | "SAVED" | "CONTACTED" | "DISCARDED";
export interface Prospect {
  company: Company; affinity: Affinity; reasoning: ReasoningSession; status: ProspectStatus;
}
export type OutreachChannel = "EMAIL" | "LINKEDIN" | "CALL" | "DEMO";
export interface OutreachStrategy { channel: OutreachChannel; message: string; arguments: string[]; }
export interface SavedProspect {
  id: string; workspaceId: string; createdAt: string; prospect: Prospect; outreachStrategy: OutreachStrategy | null;
}
