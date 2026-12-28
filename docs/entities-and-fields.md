# Entities and fields

Every field of the ML service's main models and the backend's database entities. The code is the
source of truth: `ml-service/app/models/schemas.py` and the entity classes under
`backend/src/main/java/com/resumeanalyser/`.

## 1. ML service models

Text and list fields of a profile are cut to a maximum length, so that they always fit the database.

### 1.1 `ResumeProfile`

| Field | Type | Notes |
|---|---|---|
| `name`, `email`, `phone` | text | Empty when not found |
| `skills` | list of text | Official names, at most 150 |
| `experience` | list of `ExperienceEntry` | `title`, `organization`, `duration`, `description`. The local parser leaves `description` empty |
| `education` | list of `EducationEntry` | `degree`, `institution`, `year` |

### 1.2 `DomainDetection`

| Field | Type | Notes |
|---|---|---|
| `domain`, `name` | text | Id and display name of the field |
| `confidence` | number | 0.5 means a coin flip between two fields |
| `engine` | `local` or `llm` | Who reads the resume; `local` for every field as shipped |

### 1.3 `RoleMatch` and `GapAnalysis`

| Field | Type | Notes |
|---|---|---|
| `role`, `domain`, `description` | text | From the role catalogue |
| `score` | number | Similarity, two decimals |
| `matched_skills`, `missing_skills` | lists | Exact names. `GapAnalysis` repeats `role` and `missing_skills` |

### 1.4 `AnalyzeResponse`

| Field | Type | Notes |
|---|---|---|
| `profile`, `domain`, `ats_score`, `matches`, `gaps` | | The models on this page |
| `recommendations_locked`, `lock_reason` | yes/no, text | Only for a field set to `llm` that can't use it |
| `explanation`, `explanation_source` | text | The advice, and `template` or `llm` |
| `engine_fingerprint` | `EngineFingerprint` | See 1.5 |
| `ai_extraction_used`, `llm_usage` | yes/no, totals | What the analysis spent on LLM calls |

### 1.5 `EngineFingerprint`

| Field | Meaning |
|---|---|
| `engine_version` | For example `0.5.5` |
| `ner_model_sha`, `embed_model_sha` | Hash of each model's configured name and pin |
| `taxonomy_sha` | Hash of the skill, role and field files |
| `weights_snapshot_id` | The weights in use; `uniform` when none were sent |

### 1.6 `AtsCheck` and `AtsScoreResponse`

| Field | Type | Notes |
|---|---|---|
| `AtsCheck.name` | text | For example `contact_email`; see [Low-level design §5](lld.md#5-ats-scoring-rubric) |
| `AtsCheck.passed` | yes/no | |
| `AtsCheck.detail` | text | For example `142 words (minimum 150)` |
| `AtsScoreResponse.score`, `max_score` | number | The maximum is 90, or 110 with keywords |
| `AtsScoreResponse.checks` | list | Always in the same order |

### 1.7 `JdMatchResponse` and `RankedJob`

| Field | In | Notes |
|---|---|---|
| `score`, `coverage`, `similarity` | Both | Total, share of skills you have, closeness in meaning |
| `role_fit` | `RankedJob` | How well the title fits your top roles |
| `jd_skills` | `JdMatchResponse` | Skills found in the pasted text |
| `matched_skills`, `missing_skills`, `explanation` | Both | |
| `closest_role` | Both | A catalogue role, or one of your top roles |

## 2. Database entities

Every entity has a UUID `id`. Column names are the same words in snake case.

### 2.1 Accounts and resumes

| Entity | Fields |
|---|---|
| `User` | `email`, `passwordHash` (BCrypt), `role` (`USER` or `ADMIN`), `createdAt` |
| `Resume` | `user`, `fileRef` (key in MinIO), `version`, `uploadedAt` |
| `ParsedProfile` | `resume`, `name`, `email`, `phone`, `skills`, `experience`, `education`, `atsScore`, `atsMaxScore`, `atsChecks`, `explanation`, `explanationSource`, `domain`, `domainName`, `domainConfidence`, `domainEngine`, `recommendationsLocked`, `lockReason` |

### 2.2 Matching and learning

| Entity | Fields |
|---|---|
| `Role` | `title`, `description`, `domain` |
| `Recommendation` | `user`, `role`, `resume`, `matchScore`, `matchedSkills`, `missingSkills`, `createdAt` |
| `Feedback` | `recommendation`, `skillVectorVersion`, `helpful`, `createdAt` |
| `SkillVector` | `role`, `skill`, `weight`, `versionTimestamp`, `current` |
| `MarketSkillDemand` | `roleTitle`, `skill`, `share`, `jobCount`, `computedAt` |

`SkillVector` holds one skill's weight in one role. The name is older than the design.

### 2.3 Jobs

| Entity | Fields |
|---|---|
| `Company` | `name`, `domain` (website), `city`, `source`, `wikidataId`, `status`, `atsProvider`, `atsSlug`, `detectedBy`, `careersUrl`, `sector`, `area`, `fundingStage`, `teamSize`, `founded`, `tags`, `lastCheckedAt`, `lastFetchedAt`, `lastError`, `createdAt` |
| `JobPosting` | `company`, `externalId`, `title`, `location`, `workplaceType`, `employmentType`, `department`, `url`, `applyUrl`, `description`, `skills`, `publishedAt`, `firstSeenAt`, `lastSeenAt`, `active` |
| `SavedJob` | `user`, `jobPosting`, `status`, `savedAt`, `updatedAt` |
| `WatchedCompany` | `user`, `company`, `addedAt` |

`Company.status` is `PENDING` (not checked), `ACTIVE` (feed found) or `UNSUPPORTED` (no feed we can
read). `JobPosting.skills` is empty until the skills have been extracted.

## Related documents

[Class diagram](class-diagram.md) · [Database schema](database-schema.md)
