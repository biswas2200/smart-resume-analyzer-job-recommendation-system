# UML diagrams: index

| Diagram | Where |
|---|---|
| Use case | [Use cases](use-case-diagram.md) |
| Class | [Class diagram](class-diagram.md) |
| Entity-relationship | [Entity diagram](entity-diagram.md) |
| Sequence | [Low-level design §3](lld.md#3-sequence-diagram-one-upload) |
| Activity | [Process flow](process-flow.md) |
| Data flow | [Data flow](dfd.md) |
| Deployment | [Architecture §5](architecture.md#5-deployment-view) |
| Component | Below |

## 1. Component diagram

An arrow means "uses".

```mermaid
flowchart TB
    subgraph FE["Frontend"]
        PG["pages"] --> CO["components"]
        PG --> AP["api"]
        AP --> CR["core/http.js"]
    end

    subgraph BE["Backend"]
        AU["auth"] --> AC["account"]
        AD["admin"] --> AC
        RS["resume"] --> RC["recommendation"]
        RS --> CL["client"]
        RC --> SV["skillvector"]
        FB["feedback"] --> SV
        JB["job"] --> SV
        JB --> CL
        JB --> FD["job.feed"]
    end

    subgraph ML["ML service"]
        RT["routers"] --> PI["analysis_pipeline"]
        RT --> JR["job_ranker, jd_matcher,<br/>market_demand_analyzer"]
        PI --> DC["domain_classifier"]
        PI --> PR["resume_parser"]
        PI --> AT["ats_scorer"]
        PI --> RM["role_matcher"]
        PI --> GA["gap_analyzer"]
        PI --> EX["explainer"]
        PR --> NP["local_ner_parser"]
        NP --> SE["sectioner"]
        NP --> DS["dictionary_skill_extractor"]
        RM --> EM["embeddings"]
        RM --> SW["skill_weights"]
        JR --> EM
        EX -.-> LC["llm_client"]
    end

    CR -->|"JSON + JWT"| BE
    CL -->|HTTP| RT
```
