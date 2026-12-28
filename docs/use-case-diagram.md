# Use case diagram

Who can do what. Everything here is built unless it is in the last section.

## Actors

| Actor | Description |
|---|---|
| Visitor | Can see the landing page, register and sign in |
| Candidate | Signed in; uses the whole product |
| Administrator | A candidate account with the `ADMIN` role; also manages accounts and job data |
| Scheduler | Starts the daily job run |

## Diagram

```mermaid
flowchart LR
    C(("Candidate"))
    A(("Administrator"))
    T(("Scheduler"))

    subgraph SYS["Smart Resume Analyser"]
        U1["Upload a resume"]
        U2["See profile, ATS score, roles, gaps, advice"]
        U3["Open or delete a version"]
        U4["Vote on a role match"]
        U5["Match a job description"]
        U6["See ranked live jobs"]
        U7["Save a job and track its status"]
        U8["Browse, watch or add a company"]
        U9["See in-demand skills"]
        U10["Look up an account, change its role"]
        U11["Find companies and their job feeds"]
        U12["Refresh jobs, skills and demand"]
        U13["Recompute or export skill weights"]
    end

    C --> U1
    C --> U2
    C --> U3
    C --> U4
    C --> U5
    C --> U6
    C --> U7
    C --> U8
    C --> U9
    A --> U10
    A --> U11
    A --> U12
    A --> U13
    T --> U12
```

## Main use cases

| Use case | Needs | Result |
|---|---|---|
| Upload a resume | A PDF or DOCX up to 5 MB with readable text | A new version with profile, scores and matches |
| Vote on a match | An own match | A stored vote; every fifth vote on a role updates its weights |
| Match a job description | An analysed resume; up to 20,000 characters | Score, matched and missing skills. Nothing is stored |
| See ranked jobs | Nothing; without a resume, newest first | Jobs with score, reason and a link to the original |
| Add a company | A name and website | The company is watched, and its job feed is looked for |
| Delete a version | An own version | File, profile, matches and votes are removed |

Administrators have no screen of their own: these tasks run through the API, for example in Swagger
UI.

## Not built

Editing skills or roles without a code change, exporting a report, deleting an account, resetting a
password, and analysing many resumes at once.

## Related documents

[SRS](srs.md) · [Process flow](process-flow.md) · [Low-level design](lld.md)
