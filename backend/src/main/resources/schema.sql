CREATE TABLE IF NOT EXISTS workspace (
    id    VARCHAR(64)  PRIMARY KEY,
    owner VARCHAR(255) NOT NULL,
    name  VARCHAR(255) NOT NULL
);

-- Source knowledge (immutable, one per workspace). Stored as a JSON document.
CREATE TABLE IF NOT EXISTS knowledge_base (
    workspace_id VARCHAR(64) PRIMARY KEY,
    content      CLOB        NOT NULL
);

-- One pipeline execution: the full explainable chain (ICP + assessments with
-- reasoning, evidence and affinity) as a JSON document.
CREATE TABLE IF NOT EXISTS prospecting_run (
    id           VARCHAR(64) PRIMARY KEY,
    workspace_id VARCHAR(64) NOT NULL,
    created_at   TIMESTAMP   NOT NULL,
    result       CLOB        NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_prospecting_run_workspace ON prospecting_run (workspace_id);

-- A user decision: a Company elevated from a ProspectingRun assessment to a Prospect,
-- with its OutreachStrategy once generated (nullable until then).
CREATE TABLE IF NOT EXISTS saved_prospect (
    id                VARCHAR(64) PRIMARY KEY,
    workspace_id      VARCHAR(64) NOT NULL,
    created_at        TIMESTAMP   NOT NULL,
    prospect          CLOB        NOT NULL,
    outreach_strategy CLOB
);

CREATE INDEX IF NOT EXISTS idx_saved_prospect_workspace ON saved_prospect (workspace_id);
