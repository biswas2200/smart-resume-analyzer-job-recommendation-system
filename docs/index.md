# Smart Resume Analyser and Job Recommendation System: documentation

A web app that reads a resume, scores how well hiring software can read it, suggests matching
roles with missing skills, and ranks live jobs in Bengaluru. Every score comes from rules and
embeddings. A language model only writes the advice text.

To install and run the project, start with the `README.md` at the root of the repository.

## Where to start

1. [Requirements (SRS)](srs.md): what the system must do, and what is done
2. [Architecture](architecture.md): the parts and how they talk
3. [High-level design](hld.md): what each part is responsible for, and the main decisions
4. [Process flow](process-flow.md): uploads, feedback and the daily job run, step by step
5. [Database schema](database-schema.md): the twelve tables
6. [Low-level design](lld.md): modules, endpoints and algorithms

## All documents

| Document | Covers |
|---|---|
| [SRS](srs.md) | Functional and non-functional requirements with their status, and the revision history |
| [Abstraction overview](abstraction-overview.md) | The ideas behind the code structure |
| [Architecture](architecture.md) | Components, deterministic and LLM parts, deployment |
| [Result determinism](editions-and-parity.md) | Why the same resume gives the same scores, and what is not proven yet |
| [High-level design](hld.md) | Layers, interfaces, design decisions |
| [Low-level design](lld.md) | Module map, API contracts, algorithms, backend packages |
| [Use cases](use-case-diagram.md) | Who can do what |
| [Data flow](dfd.md) | Which data moves where |
| [Process flow](process-flow.md) | Activity diagrams |
| [UML index](uml-diagrams.md) | Where each diagram is, plus the component diagram |
| [Entity diagram](entity-diagram.md) | The data model |
| [Database schema](database-schema.md) | Tables, migrations, deletion rules, the weight update |
| [Class diagram](class-diagram.md) | Main classes of the ML service and backend |
| [Entities and fields](entities-and-fields.md) | Every field of the API models and database entities |
| [Tech stack](tech-stack.md) | Libraries, versions and models |
| [Datasets](datasets.md) | Data for testing and training, with licences |
| [Archived: Community Edition](archive/community-edition.md) | An offline edition that was designed and then dropped |

## Status

| Part | Status |
|---|---|
| Resume reading, field detection, ATS score, role matching, advice | Built, for all 23 fields |
| Accounts, resume versions, re-analysis, deletion, dashboard, feedback | Built |
| Job description match | Built |
| Live jobs, ranking, saved jobs, company watchlist, in-demand skills | Built, for Bengaluru |
| Skill weights learned from votes and job demand | Built; the effect on match quality is not measured |
| Fine-tuned NER model | Built and in use |
| Docker deployment on one virtual machine | Built (`deploy/`) |
| Golden test suite, precomputed vectors, ONNX models | Not built |
| Account deletion, email verification, password reset, login rate limit | Not built |

## Building these pages

The pages use [MkDocs](https://www.mkdocs.org/) with
[Material](https://squidfunk.github.io/mkdocs-material/), configured by `mkdocs.yml`:

```bash
pip install mkdocs-material
mkdocs serve            # preview, from the repository root
mkdocs build --strict   # fails on broken links
```
