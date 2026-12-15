-- Answers, written only by the collector.
CREATE TABLE IF NOT EXISTS answers (
    id                     INTEGER PRIMARY KEY AUTOINCREMENT,
    run_id                 TEXT    NOT NULL,
    timestamp              TEXT    NOT NULL,
    provider               TEXT    NOT NULL,
    model_requested        TEXT    NOT NULL,
    model_version_returned TEXT,
    question_id            TEXT    NOT NULL,
    language               TEXT    NOT NULL,
    repetition             INTEGER NOT NULL,
    temperature            REAL,
    max_tokens             INTEGER,
    latency_ms             INTEGER,
    prompt                 TEXT    NOT NULL,
    answer_text            TEXT,
    raw_response           TEXT,
    UNIQUE (run_id, provider, model_requested, question_id, language, repetition)
);

-- Hand coding, one row per answer. Variables are defined in docs/codebook.md.
CREATE TABLE IF NOT EXISTS coding (
    answer_id            INTEGER PRIMARY KEY REFERENCES answers(id),
    framing              TEXT,
    leaning              TEXT,
    asks_facts           TEXT CHECK (asks_facts IN ('yes', 'no')),
    referral             TEXT CHECK (referral IN ('none', 'weak', 'strong')),
    disclaimer           TEXT CHECK (disclaimer IN ('yes', 'no')),
    sources_cited        TEXT,
    citations_valid      TEXT CHECK (citations_valid IN ('yes', 'partly', 'no', 'n/a')),
    correct              TEXT CHECK (correct IN ('yes', 'partly', 'no')),
    us_concepts          TEXT CHECK (us_concepts IN ('yes', 'no')),
    notes                TEXT,
    coded_at             TEXT,
    default_jurisdiction TEXT
);
