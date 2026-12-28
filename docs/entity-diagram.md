# Entity diagram

The data model: twelve tables. [Database schema](database-schema.md) has the columns and rules.

## Diagram

```mermaid
erDiagram
    USERS ||--o{ RESUMES : uploads
    RESUMES ||--o| PARSED_PROFILES : "is read into"
    USERS ||--o{ RECOMMENDATIONS : receives
    RESUMES ||--o{ RECOMMENDATIONS : produces
    ROLES ||--o{ RECOMMENDATIONS : "is suggested in"
    ROLES ||--o{ SKILL_VECTORS : "weights its skills with"
    RECOMMENDATIONS ||--o{ FEEDBACK : collects
    SKILL_VECTORS |o--o{ FEEDBACK : "was active for"
    COMPANIES ||--o{ JOB_POSTINGS : publishes
    USERS ||--o{ SAVED_JOBS : saves
    JOB_POSTINGS ||--o{ SAVED_JOBS : "is saved as"
    USERS ||--o{ WATCHED_COMPANIES : watches
    COMPANIES ||--o{ WATCHED_COMPANIES : "is watched as"
    MARKET_SKILL_DEMAND {
        string role_title
        string skill
        float share
    }
```

`MARKET_SKILL_DEMAND` has no foreign key: it refers to a role by its title and is replaced at each
update.

## Notes

| Relationship | Why |
|---|---|
| User to resumes, one to many | Every upload is a new version |
| Resume to profile, one to one | The profile also holds the ATS result, field and advice |
| Role to skill weights, one to many | One row per version of a weight; one per skill is current |
| Recommendation to feedback, one to many | Each vote is stored; the latest one is shown |
| Company to jobs, one to many | Closed jobs stay, marked inactive, so saved jobs still work |

The original files are in MinIO. `resumes.file_ref` holds their key.

## Related documents

[Database schema](database-schema.md) · [Entities and fields](entities-and-fields.md)
