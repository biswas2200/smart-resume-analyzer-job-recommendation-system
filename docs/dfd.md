# Data flow diagram (DFD)

Which data moves where. [Process flow](process-flow.md) shows the order of steps.

## Level 0: the system and its surroundings

```mermaid
flowchart LR
    C["Candidate"] -->|"resume, votes, job description,<br/>saved jobs, watched companies"| S(("Smart Resume<br/>Analyser"))
    S -->|"profile, scores, roles, gaps,<br/>advice, ranked jobs"| C
    A["Administrator"] -->|"job tasks, companies, roles of accounts"| S
    F["Lever, Greenhouse, Ashby"] -->|open jobs| S
    W["Wikidata, Bangalore Startup Map"] -->|companies| S
    S -.->|"name, field, scores, skills"| G["Gemini on Vertex AI"]
    G -.->|advice text| S
```

Gemini gets the finished results and the candidate's name, not the resume text.

## Level 1: analysing a resume

```mermaid
flowchart TB
    B["Backend"] -->|file| P1(("1<br/>Extract text"))
    P1 -->|text| P2(("2<br/>Detect field"))
    P1 -->|"text, hidden words"| P3(("3<br/>Score ATS"))
    P1 -->|text| P4(("4<br/>Read profile"))
    P2 -->|field| P4
    P4 -->|skills| P5(("5<br/>Match roles"))
    P2 -->|field| P5
    P5 -->|matches| P6(("6<br/>Find gaps"))
    P3 --> P7(("7<br/>Explain"))
    P5 --> P7
    P6 --> P7
    P7 -->|analysis| B

    D1[("Skill dictionaries")] --> P4
    D2[("Role catalogues")] --> P5
    D3[("Skill weights")] --> P5
    D4[("NER model")] --> P4
    D2 --> P2
```

## Level 1: storing, learning and jobs

```mermaid
flowchart TB
    C["Candidate"] -->|file| P8(("8<br/>Store version"))
    P8 --> R[("resumes, parsed_profiles,<br/>recommendations")]
    P8 --> M[("MinIO files")]
    C -->|vote| P9(("9<br/>Collect votes"))
    P9 --> F[("feedback")]
    F --> P10(("10<br/>Update weights"))
    P10 --> V[("skill_vectors")]

    FE["Job feeds"] --> P11(("11<br/>Sync jobs"))
    CO[("companies")] --> P11
    P11 --> J[("job_postings")]
    J --> P12(("12<br/>Extract skills,<br/>measure demand"))
    P12 --> MD[("market_skill_demand")]
    P12 --> P10
    V -->|snapshot| ML["ML service weights"]

    J --> P13(("13<br/>Rank jobs"))
    R --> P13
    P13 -->|ranked jobs| C
    C -->|"save, watch"| SW[("saved_jobs,<br/>watched_companies")]
```

## Related documents

[Process flow](process-flow.md) · [Database schema](database-schema.md) ·
[Use cases](use-case-diagram.md)
