# Abstraction overview

The ideas behind the code structure. Each one is a boundary that lets a part be understood, tested
and replaced on its own.

## 1. The gap this project fills

Recruiter tools screen candidates for employers. Many student projects send a resume to a chatbot
and show whatever comes back. This project serves the candidate, and can show where every number
comes from.

## 2. Numbers and words are separate

```mermaid
flowchart LR
    R["Resume text"] --> C["Deterministic core<br/>rules, dictionaries, pinned local models"]
    C --> N["Scores, matches, gaps"]
    N --> E["Explainer"]
    E --> T["Template"]
    E -.-> L["Gemini"]
```

The scoring modules never import the LLM client. Only `explainer.py`, and the optional LLM reader in
`resume_parser.py`, use it. Both depend on the small `LLMClient` interface, so tests use a fake and
need no network.

## 3. Skills have one name and one position

"ReactJS" and "react.js" become "React" before anything is compared. Then each skill becomes a vector
of 384 numbers. Names give exact matched and missing lists; vectors give credit for related skills.

Each role also gives its skills weights that change over time. Every change is a new row, so the
history stays.

## 4. Variants share an interface

| Varies | Interface | Variants |
|---|---|---|
| File type | `DocumentTextExtractor` | PDF, DOCX |
| Hiring tool | `JobFeedClient` | Lever, Greenhouse, Ashby |
| LLM provider | `LLMClient` | Gemini, Groq |

A registry chooses the variant for files and hiring tools. The rest of the code doesn't know which
one is in use.

## 5. A field is data, not code

`domains.json` lists the 23 fields, and each has roles in a catalogue file. Adding a role or a field
is a data change. All fields use the same pipeline.

## 6. Layers know only their neighbour

| Layer | Knows | Does not know |
|---|---|---|
| Controller or router | HTTP, which service to call | How a result is calculated |
| Service | The business rule | HTTP |
| Repository | One table | Why the data is needed |

So most services can be tested with plain values, without a server.

## 7. Where the boundaries are weak

- `local_ner_parser.py` holds model loading, contact details, education and jobs in one file.
- The backend's `job` package holds companies, collection, ranking and the watchlist in one folder.
- `components/app-shell.js` imports helpers from `pages/dashboard-insights.js`.

## Related documents

[Architecture](architecture.md) · [High-level design](hld.md) · [Low-level design](lld.md)
