# High-level design (HLD)

What each part is responsible for, how the parts talk, and the decisions behind them.
[Architecture](architecture.md) shows the overall shape.

## 1. Layers and responsibilities

| Layer | Responsibility |
|---|---|
| Web pages | Show results and send requests. No business rules beyond checking forms early |
| Backend | Accounts and roles, resume versions, job collection, saved jobs, watchlist, skill weights. Calls the ML service |
| PostgreSQL and MinIO | Data and original files |
| ML service | Reading, scoring, matching, ranking and advice. Stateless, apart from the weights file it is sent |
| Gemini on Vertex AI | Advice text only |

## 2. Main modules

### ML service (`ml-service/app/`)

| Module | Responsibility |
|---|---|
| `routers/` | HTTP endpoints; no logic |
| `document_extraction/` | Text from PDF (multi-column aware) and DOCX; leaves out hidden text |
| `analysis_pipeline.py` | Runs one analysis in order |
| `domain_classifier.py` | Picks one of 23 fields |
| `sectioner.py` | Splits text by headings |
| `local_ner_parser.py` | Jobs, degrees and contact details |
| `dictionary_skill_extractor.py`, `skill_normalizer.py` | Finds skills and gives them one official name |
| `embeddings.py`, `role_matcher.py`, `gap_analyzer.py` | Role ranking and missing skills |
| `ats_scorer.py` | The ATS checks |
| `explainer.py`, `llm_client.py` | Advice text, LLM access, cost tracking |
| `jd_matcher.py`, `job_ranker.py` | Job description match and job ranking |
| `market_demand_analyzer.py`, `skill_weights.py` | Job demand per role; the weights in use |
| `fingerprint.py` | Identifies the engine version behind a result |

### Backend (`com.resumeanalyser`)

| Package | Responsibility |
|---|---|
| `auth`, `account`, `admin` | Registration, login, tokens, roles |
| `resume` | Upload, versions, re-analysis, deletion, job description match |
| `recommendation` | Role matches and the dashboard |
| `feedback`, `skillvector` | Votes and versioned skill weights |
| `job` | Companies, job feeds, ranking, saved jobs, watchlist, market demand |
| `client` | HTTP client for the ML service |
| `common` | Error format, logging, API documentation |

## 3. Design decisions

1. **The LLM never decides.** Scores and rankings come from code that gives the same answer each
   time.
2. **One scoring engine.** The backend never calculates a match; it stores what the ML service
   returns.
3. **One ML call per upload.** The profile, scores, matches and advice arrive together.
4. **Exact names for gaps, meaning for scores.** PostgreSQL raises the score for a role that wants
   SQL, but SQL is still listed as missing.
5. **Round, then sort.** Scores are rounded to two decimals before sorting and ties go by name, so
   small differences between computers don't change the order.
6. **Variants behind one interface.** File types, hiring tools and LLM providers each share an
   interface, so adding one doesn't change its callers.
7. **Weights are versioned.** An update adds a row and keeps the old one.
8. **Skills of a job are extracted once.** They are stored with the job and reused for every user.
9. **Grouped by feature.** Each backend package holds its own controller, service, repository and
   entities.
10. **Roles are checked twice for administration.** `/admin/**` is restricted in `SecurityConfig`,
    and the controllers repeat it with `@PreAuthorize`.

## 4. Interfaces

| From | To | How | Access |
|---|---|---|---|
| Browser | Backend | HTTPS, JSON | JWT in the `Authorization` header |
| Backend | ML service | HTTP, JSON or multipart | None: private network only |
| Backend | PostgreSQL | JDBC | User and password from the environment |
| Backend | MinIO | S3 API | Keys from the environment |
| Backend | Job feeds, Wikidata, Startup Map | HTTPS, read only | None: public data |
| ML service | Vertex AI and the model bucket | HTTPS | Application Default Credentials |

## 5. Non-functional targets

The targets are in [SRS §5](srs.md#5-non-functional-requirements). Measured so far: about 1.2 s per
resume for the local pipeline, on 192 resumes, without the LLM. Not measured: load with many users
at once, and peak memory.

## Related documents

[Architecture](architecture.md) · [Low-level design](lld.md) · [SRS](srs.md)
