CREATE EXTENSION IF NOT EXISTS vector;
CREATE TABLE knowledge_document (
 id uuid PRIMARY KEY, name varchar(180) NOT NULL, category varchar(20) NOT NULL,
 classification varchar(20) NOT NULL, created_at timestamptz NOT NULL, revision bigint NOT NULL DEFAULT 0
);
CREATE TABLE document_version (
 id uuid PRIMARY KEY, document_id uuid NOT NULL REFERENCES knowledge_document(id) ON DELETE CASCADE,
 version varchar(40) NOT NULL, checksum varchar(64) NOT NULL UNIQUE,
 status varchar(20) NOT NULL, active boolean NOT NULL DEFAULT false,
 effective_date date NOT NULL, uploaded_at timestamptz NOT NULL,
 started_at timestamptz, generation uuid, content bytea NOT NULL,
 chunk_count integer NOT NULL DEFAULT 0, error_code varchar(80), revision bigint NOT NULL DEFAULT 0,
 UNIQUE(document_id, version)
);
CREATE UNIQUE INDEX one_active_version ON document_version(document_id) WHERE active;
CREATE INDEX pending_versions ON document_version(status,uploaded_at);
CREATE TABLE knowledge_embeddings (
 embedding_id uuid PRIMARY KEY, embedding vector(${dimensions}) NOT NULL,
 text text NOT NULL, metadata jsonb NOT NULL
);
CREATE INDEX embedding_metadata ON knowledge_embeddings USING gin(metadata);
CREATE TABLE retrieval_audit (
 id uuid PRIMARY KEY, occurred_at timestamptz NOT NULL, result_count integer NOT NULL,
 elapsed_ms bigint NOT NULL, outcome varchar(30) NOT NULL
);
CREATE TABLE embedding_configuration (
 id integer PRIMARY KEY CHECK(id=1), fingerprint varchar(200) NOT NULL
);
