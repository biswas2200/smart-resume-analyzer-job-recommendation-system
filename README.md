# Smart Resume Analyser and Job Recommendation System

Upload a resume (PDF or DOCX) and get an ATS score with fixes, the career roles it fits, the
skills it is missing, and live job openings in Bengaluru ranked against it.

Scores come from rules and embeddings, not from a chatbot, so they can be repeated and
explained. A language model (Gemini) only writes the advice text, and a template takes over
when it is unavailable.

**Version 0.6.0** (ML engine 0.5.5), in beta. [Documentation](docs/index.md) ·
[Backend](backend/README.md) · [ML service](ml-service/README.md) ·
[Frontend](frontend/README.md) · [Deployment](deploy/README.md)

## What it does

| Feature | Details |
|---|---|
| Resume reading | Name, contact details, skills, jobs and degrees, read by our own model on our own server. Files up to 5 MB. Scans, damaged files and password-protected files are refused with a clear message |
| Field detection | One of 23 fields, from engineering and healthcare to law and design |
| ATS score | Seven rule-based checks worth 90 points, each with how to fix it. Hidden text (white, tiny or off-page) is ignored and reported |
| Role matches | The five closest roles from a catalogue of 285, each with the skills you have and the ones to add |
| Advice | A short coaching text written by Gemini, or by a template |
| Job description match | Paste a job description and see the score, matched skills and missing skills |
| Live jobs | Open jobs in Bengaluru from companies' own public feeds, refreshed daily, ranked for your latest resume, with search and a workplace filter |
| Saved jobs | Track each application: saved, applied, interview, offer or rejected |
| Companies | Browse companies, follow up to 25, and add one that is missing |
| In-demand skills | What open jobs ask for in your top roles |
| Versions | Every upload is kept. Any version can be opened, or deleted with everything derived from it |
| Learning | "Helpful" votes and daily job demand slowly change how much each skill counts for a role |

Every account gets all of this. There are no paid tiers.

## How it works

```mermaid
flowchart LR
    U["Browser<br/>HTML, CSS, JavaScript<br/>port 4200"] -->|"JSON + JWT"| B["Backend<br/>Java 21, Spring Boot<br/>port 8080"]
    B -->|HTTP| M["ML service<br/>Python 3.12, FastAPI<br/>port 8000"]
    B --> P[("PostgreSQL<br/>accounts, results, jobs")]
    B --> S[("MinIO<br/>resume files")]
    B -.->|daily| F["Lever, Greenhouse and<br/>Ashby job feeds"]
    M -.->|advice text only| G["Gemini on Vertex AI"]
```

The browser only talks to the backend. One upload goes through these steps:

1. The backend checks the file and sends it to the ML service.
2. The ML service extracts the text, detects the field and scores the ATS checks.
3. It splits the resume into sections. Our NER model reads the jobs and degrees; a dictionary
   finds the skills.
4. It compares the skills with every role in that field and lists the gaps.
5. Gemini or the template writes the advice.
6. The backend stores the file in MinIO and the results in PostgreSQL.

### How the scores are calculated

| Score | Formula |
|---|---|
| Role match | Cosine similarity between the average meaning of your skills and the weighted average of the role's skills |
| Live job | `0.45 × skills you have × evidence + 0.30 × similar skills + 0.25 × title fit`, where `evidence = min(1, skills the job names ÷ 5)` |
| Job description | `0.6 × skills you have + 0.4 × similar skills` |
| Skill weight | `new = 0.3 × signal + 0.7 × old`, from votes and job demand |

Similarity uses the `all-MiniLM-L6-v2` embedding model. A score measures closeness; it is not the
chance of getting the job.

### How accurate the resume reader is

The NER model is our fine-tune of `yashpwr/resume-ner-bert`.

| Test | Before fine-tuning | Our model |
|---|---|---|
| 110 DataTurks resumes | 76 % | 84 % |
| 20 unseen LiveCareer resumes | 64 % | 90 % |

These are field macro F1 scores. Parser fixes in engine 0.5.5 raised them to 85 % and 91 %; they
have not been measured again since later parser changes. The DataTurks answer key was corrected
after seeing model outputs, and the second test is small. The model learned from IT resumes, so
other fields are read less reliably. Details: [training results](ml-service/training/RESULTS.md).

## Run it on your computer

You need Python 3.12, Java 21, Maven and Docker. The frontend needs nothing installed; its tests
need Node 21 or later. Run each block from the repository root, each service in its own terminal.

### 1. Database and file storage

```bash
docker compose up -d postgres minio
```

Name the two services as shown. Without the names, Compose builds and starts the whole stack.

### 2. ML service

```bash
cd ml-service
python -m venv .venv && . .venv/bin/activate
pip install torch --index-url https://download.pytorch.org/whl/cpu
pip install -r requirements.txt
cp .env.example .env
```

The trained model (about 412 MB) is not in git. Choose one way to get it:

- **You have the model archive:** unzip it so the files are in
  `ml-service/models/ner/teacher-run1/`.
- **You have access to the project's Google Cloud bucket:** run
  `gcloud auth application-default login`. The service downloads the model on its first start.
- **Neither:** use the public model it was trained from. It is less accurate, but everything
  works. Set these in `.env`:

  ```ini
  NER_MODEL_NAME=yashpwr/resume-ner-bert
  NER_MODEL_REVISION=3ea6ecf44274c0947b6e627bd36c32ec0e8c3eb8
  NER_MODEL_GCS_URI=
  ```

For advice written by Gemini, also set `GOOGLE_CLOUD_PROJECT` in `.env` and sign in with the
`gcloud` command above. Without it, set `LLM_PROVIDER=none` and the template is used. Google
access uses Application Default Credentials only; never add a Google API key.

```bash
uvicorn app.main:app --reload
```

### 3. Backend

```bash
cd backend
APP_ADMIN_EMAILS=you@example.com mvn spring-boot:run
```

Flyway creates the tables on the first start. The account you register with that email becomes
an administrator.

### 4. Frontend

```bash
python3 -m http.server 4200 --directory frontend/src
```

Open <http://localhost:4200>. The pages must be served over HTTP; opening the files directly
does not work.

### 5. Load some jobs

A new database has no jobs. Sign in with the admin account through
[Swagger UI](http://localhost:8080/swagger-ui/index.html) and call `POST /admin/jobs/discover`.
It finds companies, reads their job feeds and extracts the skills, in the background;
`GET /admin/jobs/status` shows the progress. After that, jobs refresh daily at 06:30 India time
while the backend is running.

### Everything in Docker

`docker compose up --build` runs all five services. It mounts your Google credentials file, so
run `gcloud auth application-default login` first. The model is downloaded from the project's
bucket, so your account needs access to it.

## Tests

```bash
cd backend && mvn -B -q test
```

```bash
cd ml-service && python -m pytest -q
```

```bash
cd frontend && npm test
```

The NER model and Gemini are mocked. The ML tests download the public embedding model (about
90 MB) once. The backend's migration test runs only when `MIGRATION_TEST_DB_URL` points to an
empty PostgreSQL database, as it does in CI. [CI](.github/workflows/ci.yml) runs all three suites
on every pull request and every push to `main`.

## Main settings

| Variable | Part | Default | Purpose |
|---|---|---|---|
| `APP_ADMIN_EMAILS` | Backend | empty | Accounts that become administrators |
| `JWT_SECRET` | Backend | development only | Signs the login tokens. Set your own in any real deployment |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Backend | local PostgreSQL | Database |
| `ML_SERVICE_BASE_URL` | Backend | `http://localhost:8000` | Where the ML service runs |
| `CORS_ALLOWED_ORIGINS` | Backend | `http://localhost:4200` | Where the pages are served from |
| `JOBS_REFRESH_CRON` | Backend | `0 30 6 * * *` | Daily job refresh, India time; `-` turns it off |
| `LLM_PROVIDER` | ML service | `gemini` | `gemini`, `groq` or `none` |
| `GOOGLE_CLOUD_PROJECT` | ML service | empty | Project that pays for Gemini, about $0.00008 per analysis |
| `NER_MODEL_NAME`, `NER_MODEL_REVISION` | ML service | our model | Which NER model to load, and its pin |

Every setting: [application.yml](backend/src/main/resources/application.yml) and
[.env.example](ml-service/.env.example).

## Project structure

| Folder | Contents |
|---|---|
| [`frontend/`](frontend/README.md) | Web pages: plain HTML, one CSS file, JavaScript modules, no build step |
| [`backend/`](backend/README.md) | Accounts, resumes, jobs and the database, grouped by feature |
| [`ml-service/`](ml-service/README.md) | Resume reading, scoring, matching and job ranking; training code in `training/` |
| [`deploy/`](deploy/README.md) | Docker Compose and Caddy for one virtual machine |
| [`docs/`](docs/index.md) | Requirements, architecture, design and database |

API documentation: [backend](http://localhost:8080/swagger-ui/index.html) and
[ML service](http://localhost:8000/docs), while they are running.

## Where the jobs come from

Company names come from Wikidata and the public pages of the
[Bangalore Startup Map](https://www.bangalorestartupmap.com). Jobs come only from the public feeds of
Lever, Greenhouse and Ashby, and every job links to the original posting. LinkedIn, Naukri and
Indeed are not scraped.

## Known limits

- Resumes must be in English and contain real text.
- Jobs cover one city and three hiring tools. Companies on Workday or Keka are listed without
  their jobs.
- Emails are not verified, there is no password reset, and login attempts are not limited.
- A resume can be deleted; a whole account cannot yet.
- Resume files are not encrypted by the application.

## Contributing and licence

Work on a branch and open a pull request to `main`; see [CONTRIBUTING.md](CONTRIBUTING.md).
[AGENTS.md](AGENTS.md) lists the project's rules. All rights reserved: see [LICENSE](LICENSE).
