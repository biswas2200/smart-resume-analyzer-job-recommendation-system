# Class diagram

The main classes of both services. [Entities and fields](entities-and-fields.md) lists every field.

## 1. ML service

### 1.1 The result of an analysis (`models/schemas.py`)

```mermaid
classDiagram
    class AnalyzeResponse {
        +ResumeProfile profile
        +DomainDetection domain
        +AtsScoreResponse ats_score
        +RoleMatch[] matches
        +GapAnalysis[] gaps
        +bool recommendations_locked
        +str explanation
        +str explanation_source
        +EngineFingerprint engine_fingerprint
    }
    class ResumeProfile {
        +str name
        +str email
        +str phone
        +str[] skills
        +ExperienceEntry[] experience
        +EducationEntry[] education
    }
    class DomainDetection {
        +str domain
        +float confidence
        +str engine
    }
    class AtsScoreResponse {
        +float score
        +float max_score
        +AtsCheck[] checks
    }
    class RoleMatch {
        +str role
        +float score
        +str[] matched_skills
        +str[] missing_skills
    }
    AnalyzeResponse *-- ResumeProfile
    AnalyzeResponse *-- DomainDetection
    AnalyzeResponse *-- AtsScoreResponse
    AnalyzeResponse *-- "0..5" RoleMatch
```

### 1.2 Interchangeable parts

Most of the ML service is modules with functions. Classes are used where there are variants.

```mermaid
classDiagram
    class LLMClient {
        <<Protocol>>
        +complete(system_prompt, user_prompt) str
    }
    class _ProviderClient {
        +complete(system_prompt, user_prompt) str
        #_generate()
    }
    class GeminiLLMClient
    class GroqLLMClient
    LLMClient <|.. _ProviderClient
    _ProviderClient <|-- GeminiLLMClient
    _ProviderClient <|-- GroqLLMClient

    class DocumentTextExtractor {
        <<Protocol>>
        +extract(file_bytes)
    }
    class PdfTextExtractor
    class DocxTextExtractor
    DocumentTextExtractor <|.. PdfTextExtractor
    DocumentTextExtractor <|.. DocxTextExtractor
```

`_ProviderClient` does the caching and cost counting; each provider only makes its own call.

## 2. Backend

### 2.1 Resumes and learning

```mermaid
classDiagram
    class User {
        -String email
        -String passwordHash
        -UserRole role
    }
    class Resume {
        -int version
        -String fileRef
    }
    class ParsedProfile {
        -List~String~ skills
        -double atsScore
        -String domain
        -String explanation
    }
    class Recommendation {
        -double matchScore
        -List~String~ matchedSkills
        -List~String~ missingSkills
    }
    class Role {
        -String title
        -String domain
    }
    class SkillVector {
        -String skill
        -double weight
        -boolean current
    }
    class Feedback {
        -boolean helpful
    }
    Resume --> User
    ParsedProfile --> Resume
    Recommendation --> User
    Recommendation --> Resume
    Recommendation --> Role
    SkillVector --> Role
    Feedback --> Recommendation
    Feedback --> SkillVector
```

### 2.2 Jobs

```mermaid
classDiagram
    class JobIngestionScheduler
    class JobFeedSyncService
    class JobSkillExtractionService
    class MarketDemandService
    class JobPostingWriter
    class JobFeedRegistry {
        +get(provider) JobFeedClient
    }
    class JobFeedClient {
        <<interface>>
        +provider() AtsProvider
        +fetch(slug) Optional
    }
    class LeverJobFeedClient
    class GreenhouseJobFeedClient
    class AshbyJobFeedClient

    JobIngestionScheduler --> JobFeedSyncService
    JobIngestionScheduler --> JobSkillExtractionService
    JobIngestionScheduler --> MarketDemandService
    JobFeedSyncService --> JobFeedRegistry
    JobFeedSyncService --> JobPostingWriter
    JobFeedRegistry --> JobFeedClient
    JobFeedClient <|.. LeverJobFeedClient
    JobFeedClient <|.. GreenhouseJobFeedClient
    JobFeedClient <|.. AshbyJobFeedClient
```

```mermaid
classDiagram
    class Company {
        -String domain
        -CompanyStatus status
        -AtsProvider atsProvider
        -String atsSlug
    }
    class JobPosting {
        -String title
        -List~String~ skills
        -boolean active
    }
    class SavedJob {
        -SavedJobStatus status
    }
    class WatchedCompany {
        -Instant addedAt
    }
    JobPosting --> Company
    SavedJob --> JobPosting
    SavedJob --> User
    WatchedCompany --> Company
    WatchedCompany --> User
```

## Related documents

[Entity diagram](entity-diagram.md) · [Low-level design](lld.md)
