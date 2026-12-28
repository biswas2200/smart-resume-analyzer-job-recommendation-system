# Tech stack

| Layer | Technology |
|---|---|
| Frontend | HTML, one CSS file with light and dark themes, JavaScript ES modules. No framework or build step. Fonts: Plus Jakarta Sans and JetBrains Mono |
| Backend | Java 21, Spring Boot 3.3.4, Spring Security with JWT (jjwt 0.12), Spring Data JPA, Flyway, MinIO client, springdoc-openapi 2.6 |
| ML service | Python 3.12, FastAPI, PyTorch (CPU), transformers, sentence-transformers |
| Database | PostgreSQL 15 |
| File storage | MinIO, compatible with S3 |
| LLM | `gemini-2.5-flash-lite` on Vertex AI, with Application Default Credentials. Groq is an optional alternative |
| Deployment | Docker Compose; Caddy for HTTPS; one Compute Engine VM |
| CI | GitHub Actions: three test jobs on pull requests and on `main` |
| Tests | JUnit and Mockito, pytest, Node's built-in test runner |
| Documentation | MkDocs with Material |

## Python packages

From `ml-service/requirements.txt`:

| Package | Version | Purpose |
|---|---|---|
| `fastapi`, `uvicorn` | 0.115+, 0.30+ | Web server |
| `pydantic`, `pydantic-settings` | 2.7+, 2.3+ | Data models and settings |
| `transformers` | 4.x | NER model |
| `sentence-transformers` | 3.x | Embedding model |
| `pdfplumber`, `python-docx` | 0.11+, 1.1+ | Text from PDF and DOCX |
| `numpy` | 1.26+ | Vector calculations |
| `google-genai` | 1.x | Gemini on Vertex AI |
| `groq` | 0.9+ | Optional LLM provider |
| `python-multipart`, `python-dotenv` | | File uploads, `.env` files |
| `pytest`, `httpx` | | Tests |

Install the CPU version of `torch` first, or pip downloads the much larger GPU version.

## Models

| Model | Size | Use |
|---|---|---|
| Our NER model, fine-tuned from `yashpwr/resume-ner-bert` | About 412 MB | Jobs, degrees and colleges |
| Distilled version of it | About 250 MB | Smaller alternative, not the default |
| `all-MiniLM-L6-v2` | About 90 MB | Skill and role vectors |
| `domain_head.npz` | Small, in git | Part of the field detection |

## Data files

`ml-service/app/data/`: 138 engineering skills, 1,155 skills from other fields, 25 engineering roles,
260 roles from the 22 other fields, and the list of fields.

## Related documents

[Architecture](architecture.md) · [High-level design](hld.md)
