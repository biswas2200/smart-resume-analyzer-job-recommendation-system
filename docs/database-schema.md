# Database schema

PostgreSQL 15 with twelve tables. Flyway creates them from the numbered files in
`backend/src/main/resources/db/migration/`. Hibernate only checks at start-up that the entities fit
(`ddl-auto: validate`). [Entity diagram](entity-diagram.md) shows the relationships.

## 1. Tables

| Table | One row is | Main columns |
|---|---|---|
| `users` | An account | `email` (unique, lower case), `password_hash`, `role` |
| `resumes` | One uploaded version | `user_id`, `version`, `file_ref`; unique per user and version |
| `parsed_profiles` | What was read from a version | Contact details, `skills`, `experience`, `education`, ATS result, field, advice and its source, lock state |
| `roles` | A role that was matched at least once | `title` (unique), `description`, `domain` |
| `recommendations` | A role match for a version | `match_score`, `matched_skills`, `missing_skills` |
| `feedback` | One vote | `recommendation_id`, `helpful`, `skill_vector_version_id` |
| `skill_vectors` | One version of one skill's weight in a role | `role_id`, `skill`, `weight`, `version_timestamp`, `current` |
| `market_skill_demand` | A skill's share of a role's open jobs | `role_title`, `skill`, `share`, `job_count` |
| `companies` | A company | `domain` (unique), `status`, hiring tool and board, careers link, facts such as sector |
| `job_postings` | A job | `company_id`, `external_id` (unique per company), text, links, `skills`, `active` |
| `saved_jobs` | A job a user saved | `status`: SAVED, APPLIED, INTERVIEW, OFFER or REJECTED |
| `watched_companies` | A company a user follows | `user_id`, `company_id`, unique together |

Ids are UUIDs. Lists such as skills are stored as `jsonb`.
[Entities and fields](entities-and-fields.md) lists every column.

## 2. Migrations

| File | Change |
|---|---|
| `V1` | Accounts, resumes, profiles, roles, weights, recommendations, feedback |
| `V2` | Source of the advice: `template` or `llm` |
| `V3` | Detected field and lock state on profiles; field on roles |
| `V5` | Companies and job postings |
| `V6` | Careers link, skills per job, saved jobs |
| `V7` | Market demand |
| `V8` | Watched companies |
| `V9` | Removes the old paid tiers |
| `V10` | Company facts: sector, area, funding stage, team size, founding year, tags |
| `V11` | Lower-case emails, unique whatever the case |

There is no `V4`: it was removed together with the tiers. A migration that has run must never be
edited, because Flyway compares checksums; add a new file instead. CI applies all of them to an empty
database.

### What is deleted with what

| Delete | Also deleted |
|---|---|
| A resume version | Its profile, recommendations, their votes, and the file in MinIO |
| A user (no endpoint yet) | Resumes and all of the above, saved jobs, watched companies |
| A company | Its jobs, and their saved and watched entries |

Weights learned from deleted votes stay; they are totals and contain nothing personal. A new
analysis of a version replaces its profile and recommendations, so votes on the old ones go too.

## 3. The weight update

`SkillVectorService` calculates `new = 0.3 × signal + 0.7 × old`. A skill starts at 1.0. In one
transaction the current row gets `current = false` and a new row is added, so the history stays. A
partial index on the current rows keeps lookups fast. The signals are described in
[Process flow §4](process-flow.md).

## 4. Not in the database

- The original files are in MinIO; `file_ref` is their key.
- The ML service doesn't read PostgreSQL. Skills and role catalogues are JSON files in
  `ml-service/app/data/`, and the backend sends it the current weights over HTTP.
- The engine fingerprint of an analysis is not saved yet.

## Related documents

[Entity diagram](entity-diagram.md) · [Low-level design](lld.md)
