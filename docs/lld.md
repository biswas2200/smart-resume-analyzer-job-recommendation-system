# Low-level design (LLD)

Modules, endpoints and algorithms of the ML service and the backend, as they are in the code.

## 1. Module map

```
ml-service/app/
├── main.py                          FastAPI app, request log, GET /health
├── config.py                        settings from .env
├── logging_config.py                log format and request ids
├── models/schemas.py                request and response models
├── routers/
│   ├── analyze.py                   endpoints that take text
│   ├── upload.py                    endpoints that take a file
│   ├── jobs.py                      job skills, ranking, demand, weights
│   └── llm_usage.py                 LLM token and cost totals
├── services/
│   ├── analysis_pipeline.py         one analysis, in order
│   ├── document_extraction/         PDF and DOCX to text
│   ├── domain_classifier.py         which of 23 fields
│   ├── sectioner.py                 headings to sections
│   ├── resume_parser.py             chooses the local or the LLM reader
│   ├── local_ner_parser.py          NER model, education and job repair
│   ├── gcs_downloader.py            fetches the model at the first start
│   ├── dictionary_skill_extractor.py
│   ├── skill_normalizer.py          "ReactJS" to "React"
│   ├── embeddings.py                MiniLM vectors
│   ├── skill_weights.py             the weights in use
│   ├── role_matcher.py              role ranking
│   ├── gap_analyzer.py              missing skills
│   ├── ats_scorer.py                ATS checks
│   ├── explainer.py                 advice: Gemini or template
│   ├── llm_client.py                LLM access, cache, cost
│   ├── jd_matcher.py                pasted job description
│   ├── job_ranker.py                live jobs for a resume
│   ├── market_demand_analyzer.py    skills open jobs ask for
│   └── fingerprint.py               engine fingerprint
└── data/                            fields, roles, skills, classifier weights
```

`data/weights_snapshot.json` is written when the backend sends weights. It is not in git.

## 2. ML service endpoints

| Endpoint | Input | Output |
|---|---|---|
| `POST /analyze-file` | A PDF or DOCX file, `top_n` | Full analysis |
| `POST /analyze` | Resume text, `top_n` | Full analysis |
| `POST /parse-file`, `POST /parse` | File or text | Profile |
| `POST /detect-domain` | Text | Field, confidence, engine |
| `POST /match` | Skills, `domain`, `top_n` | Ranked roles |
| `POST /match-jd` | Skills, job description text | Score, matched and missing skills, closest role |
| `POST /ats-score` | Text, optional keywords | ATS checks |
| `POST /extract-job-skills` | Up to 200 jobs | Skills per job |
| `POST /rank-jobs` | Skills, roles, up to 5,000 jobs | Ranked jobs with reasons |
| `POST /market-demand` | Up to 20,000 jobs | Demand and signals per role |
| `PUT /weights-snapshot` | All current weights | Snapshot id and number of roles |
| `GET /health` | | Status and engine fingerprint |
| `GET /llm-usage`, `POST /llm-usage/reset` | | LLM totals since the start |

File endpoints answer 415 for other file types, and 422 for a file that can't be opened or has under
20 words. [Entities and fields](entities-and-fields.md) lists the fields of each model.

The fingerprint in a response has the engine version, hashes of the configured NER and embedding
models with their pins, a hash of the data files, and the id of the weights in use (`uniform` when
none were sent).

## 3. Sequence diagram: one upload

```mermaid
sequenceDiagram
    participant U as Browser
    participant B as Backend
    participant M as ML service
    participant G as Gemini
    participant S as MinIO
    participant P as PostgreSQL

    U->>B: POST /resumes (file, JWT)
    B->>B: check size and user
    B->>M: POST /analyze-file?top_n=5
    M->>M: extract text, detect field, ATS checks
    M->>M: sections, NER, skills, roles, gaps
    M->>G: finished results
    alt Gemini answers
        G-->>M: advice
    else unavailable
        M->>M: fill in the template
    end
    M-->>B: analysis
    B->>S: store the file
    B->>P: save version, profile, matches
    B-->>U: 201 with the new version
```

## 4. Algorithms

### Field detection (`domain_classifier.py`)

Each field gets `0.4 × dictionary share + 0.3 × headline to role title + 0.2 × opening to role +
0.05 × opening to field description`, plus `0.35 ×` the probability from a small trained classifier
(`domain_head.npz`). One rule comes first: with at least three engineering skills, and no other field
with more, the field is engineering. Confidence is `winner ÷ (winner + runner-up)`.

### Reading a resume (`local_ner_parser.py`)

1. Repair broken characters and split into sections. Without headings, use the whole text.
2. Run the NER model on Experience and Education, in chunks of 380 words that overlap by 50.
3. Take contact details with patterns, and skills from the dictionary and the Skills section. NER
   skill spans are added for engineering only.
4. Rebuild education from its lines: each degree owns the lines around it and takes the first
   institution and the latest year there.
5. Repair jobs from their lines: cut-off titles, skipped jobs, dates.

### Role matching (`role_matcher.py`)

1. Normalise the skills. The resume's vector is the mean of its skill vectors.
2. A role's vector is the weighted mean of its skill vectors.
3. Score is their cosine similarity, rounded to two decimals.
4. Sort by score, then role name. Matched and missing skills compare exact names.

Only roles of the detected field are compared.

### Job ranking (`job_ranker.py`)

`0.45 × coverage × evidence + 0.30 × similarity + 0.25 × role fit`, where
`evidence = min(1, job skills ÷ 5)`. When a job's skills can't be read, the score is `0.5 × role fit`.
Role fit compares the job title with the user's top three roles.

### Job description match (`jd_matcher.py`)

`0.6 × coverage + 0.4 × similarity`. Nothing is stored.

## 5. ATS scoring rubric

| Check | Points | Passes when |
|---|---|---|
| `contact_email` | 15 | An email address is found |
| `contact_phone` | 10 | A phone number is found |
| `section_experience` | 15 | The text contains "experience" or "employment history" |
| `section_education` | 15 | The text contains "education" or "academic background" |
| `section_skills` | 15 | The text contains "skills" or "core competencies" |
| `sufficient_length` | 10 | At least 150 words |
| `no_hidden_text` | 10 | The file has no white, tiny or off-page text |
| `keyword_coverage` | 20 | Only when keywords are sent; partial points |

The maximum is 90, or 110 with keywords.

## 6. Errors

| Situation | Backend answer |
|---|---|
| Invalid input, or a file over 5 MB | 400 |
| No token, or an expired one | 401 |
| Wrong role | 403 |
| Something that is not yours, or does not exist | 404 |
| Email already registered, watchlist full | 409 |
| File type not accepted | 415 |
| Scanned or damaged file | 422 |
| Watchlist changed too often | 429 with `Retry-After` |
| ML service or MinIO unavailable | 502 |
| Anything unexpected | 500 with a `traceId` that is also in the logs |

## 7. Backend design

### 7.1 Packages and endpoints

| Package | Endpoints |
|---|---|
| `auth` | `POST /auth/register`, `POST /auth/login`, `GET /auth/me` |
| `admin` | `GET /admin/users`, `PATCH /admin/users/{id}/role` |
| `resume` | `POST /resumes`, `GET /resumes`, `GET /resumes/{id}/profile`, `POST /resumes/{id}/reanalyze`, `POST /resumes/{id}/jd-match`, `DELETE /resumes/{id}` |
| `recommendation` | `GET /recommendations/dashboard` |
| `feedback` | `POST /feedback`, `GET /feedback/{recommendationId}` |
| `skillvector` | `GET /roles/{roleId}/skill-vectors`, `POST /roles/{roleId}/skill-vectors/recompute` (admin), `GET /roles/skill-vectors/snapshot` (admin) |
| `job` | `/jobs`, `/watchlist` and `/admin/jobs`; full list in `backend/README.md` |

Services are plain classes with constructor injection. Business rules stay out of controllers.
Responses use DTOs, never entities.

### 7.2 Sign-in and roles

Passwords are hashed with BCrypt. Tokens are JWTs signed with HMAC-SHA256, valid for 24 hours, and
contain only the email. The role is read from the database on every request, so a change applies at
once. Only registration, login and the API documentation are public.

### 7.3 Jobs

`JobIngestionScheduler` runs one task at a time. The daily task runs `JobFeedSyncService` (read
feeds), `JobSkillExtractionService` (skills of new or changed jobs) and `MarketDemandService`
(demand and weights). Each hiring tool has a `JobFeedClient`; `JobFeedRegistry` returns the right
one. `JobPostingWriter` handles one company per transaction, so one bad feed doesn't affect others.

### 7.4 Weights snapshot

`SkillVectorSnapshotService` collects every current weight as `role → skill → weight`, with an id
and a SHA-256. `MarketDemandService` sends it to the ML service after each demand update.
Administrators can also read it at `GET /roles/skill-vectors/snapshot`. Weights changed by votes
reach the ML service with the next daily update.

## Related documents

[High-level design](hld.md) · [Class diagram](class-diagram.md) ·
[Database schema](database-schema.md)
