# System architecture

Three services: static web pages, a Spring Boot backend and a Python ML service. PostgreSQL holds
the data and MinIO holds the files.

## 1. Why this architecture

Many resume tools send the whole resume to a chatbot and show the answer. The score then changes
between runs, and nobody can say where it came from.

Here, plain code and pinned local models do all the reading, matching and scoring. An LLM only
turns finished numbers into advice. It never sets a score or a ranking, so results can be
repeated, explained and tested. [Result determinism](editions-and-parity.md) has the details.

## 2. Component diagram

```mermaid
flowchart TB
    UI["Web pages (frontend/)<br/>upload, dashboard, jobs, saved, companies"]

    subgraph BE["Backend (backend/)"]
        AUTH["auth, account, admin"]
        RES["resume"]
        REC["recommendation"]
        FB["feedback"]
        SV["skillvector"]
        JOB["job<br/>companies, feeds, ranking, watchlist"]
        CL["client: MlServiceClient"]
    end

    subgraph ML["ML service (ml-service/)"]
        PIPE["analysis_pipeline<br/>read, detect field, score, match, explain"]
        JD["jd_matcher"]
        JR["job_ranker"]
        MD["market_demand_analyzer"]
    end

    PG[("PostgreSQL")]
    S3[("MinIO")]
    LLM["Gemini on Vertex AI"]
    FEEDS["Lever, Greenhouse, Ashby"]
    SRC["Wikidata, Bangalore Startup Map"]

    UI -->|"JSON + JWT"| BE
    RES --> S3
    RES --> REC
    FB --> SV
    JOB --> SV
    RES --> CL
    JOB --> CL
    BE --> PG
    JOB --> FEEDS
    JOB --> SRC
    CL -->|HTTP| PIPE
    CL -->|HTTP| JD
    CL -->|HTTP| JR
    CL -->|HTTP| MD
    PIPE -.->|advice only| LLM
```

The browser never calls the ML service. The ML service has no database: it gets work, does it and
returns the answer.

## 3. The deterministic core and the LLM

| Task | Done by | LLM? |
|---|---|---|
| Text from PDF and DOCX | `document_extraction/` | No |
| Field detection | Dictionaries, embeddings and a small trained classifier | No |
| Jobs, degrees, colleges | Our NER model and repair rules | No |
| Skills | Dictionary, plus NER spans for engineering | No |
| ATS score | Rules | No |
| Role match, job ranking, job description match | Embeddings and set comparison | No |
| Advice text | Gemini, or a template | Yes |

If Gemini fails, only the wording of the advice changes. A field can be switched to LLM reading by
setting its `engine` to `llm` in `domains.json`; no field ships that way.

## 4. Learning from use

Each role gives each skill a weight, starting at 1. Two signals move it: "helpful" votes, after
every fifth vote on a role, and the daily share of open jobs that ask for the skill. The backend
stores a new version of each weight. After the daily job run it sends all current weights to the
ML service, which uses them for matching. See [Process flow §4](process-flow.md).

## 5. Deployment view

```mermaid
flowchart LR
    B["Browser"] -->|HTTPS| C["Caddy"]
    subgraph VM["One Compute Engine VM, Docker Compose"]
        C --> N["frontend: nginx<br/>serves pages, passes /api on"]
        N --> BE["backend"]
        BE --> ML["ml-service"]
        BE --> PG[("PostgreSQL")]
        BE --> MN[("MinIO")]
    end
    ML -.->|ADC| V["Vertex AI"]
    ML -.->|"ADC, first start"| G["Storage bucket: NER model"]
```

Only Caddy can be reached from outside. The VM is an `e2-standard-2` (2 vCPU, 8 GB). The runbook is
`deploy/README.md`. Training ran on a separate GPU machine that is not part of the running system.

## 6. One upload, end to end

1. The browser sends the file to `POST /resumes`.
2. The backend checks the size and calls the ML service's `POST /analyze-file` once.
3. The ML service extracts the text. A file that can't be opened, or has under 20 words, is
   refused with 422.
4. It detects the field and scores the ATS checks.
5. It splits the text into sections, reads jobs and degrees with the NER model, and finds skills.
6. It ranks the roles of that field and lists the missing skills.
7. Gemini or the template writes the advice.
8. The backend stores the file in MinIO, then the version, profile and matches in PostgreSQL.

The analysis runs before anything is stored, so a failed analysis leaves nothing behind.

## 7. Known weak points

- Calls from the backend to the ML service have no time limit of their own.
- The database transaction stays open during the analysis.
- If saving the rows fails after the file was stored, the file stays in MinIO.
- The daily job run and the watchlist rate limit assume one running backend.

## Related documents

[High-level design](hld.md) · [Low-level design](lld.md) · [Data flow](dfd.md) ·
[Tech stack](tech-stack.md)
