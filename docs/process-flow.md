# Process flow

The main flows, with their decisions and failures.

## 1. Analysing a resume

```mermaid
flowchart TD
    A(["File arrives at the ML service"]) --> B{"PDF or DOCX?"}
    B -- No --> E1["415"]
    B -- Yes --> C{"Opens, and has at least 20 words?"}
    C -- No --> E2["422 with the reason"]
    C -- Yes --> D["Detect the field, score ATS checks"]
    D --> F["Split into sections"]
    F --> G["NER on Experience and Education"]
    F --> H["Dictionary finds skills"]
    G --> I["Join and repair the profile"]
    H --> I
    I --> J["Rank the field's roles, list gaps"]
    J --> K{"Gemini available?"}
    K -- Yes --> L["Gemini writes the advice"]
    K -- No --> M["Template writes the advice"]
    L --> N(["Return the analysis"])
    M --> N
```

## 2. From upload to dashboard

```mermaid
flowchart TD
    A(["User picks a file"]) --> B{"PDF or DOCX, up to 5 MB?"}
    B -- No --> E["Message on the page"]
    B -- Yes --> C["Backend asks the ML service to analyse it"]
    C --> D{"Analysis worked?"}
    D -- No --> F["Error shown, nothing stored"]
    D -- Yes --> G["Store the file, then version, profile and matches"]
    G --> H(["Dashboard shows the latest version"])
    H --> I["Open or delete a version"]
```

Deleting a version removes its file, profile, matches and votes. It can't be undone.

## 3. Matching a job description

```mermaid
flowchart LR
    A(["Paste the text"]) --> B["Find its skills"]
    B --> C["Compare with the resume's stored skills"]
    C --> D(["Score, matched, missing, closest role"])
```

## 4. Learning: votes and job demand update the weights

```mermaid
flowchart TD
    A(["User votes on a match"]) --> B["Save the vote"]
    B --> C{"Fifth, tenth, ... vote on this role?"}
    C -- No --> Z(["Done"])
    C -- Yes --> D["Signal: share of helpful votes per skill"]
    J(["Daily job run"]) --> K["Signal: 0.5 + 0.5 × share ÷ top share"]
    D --> E["new = 0.3 × signal + 0.7 × old"]
    K --> E
    E --> F["Save a new version, keep the old one"]
    F --> G["Sent to the ML service after the daily run"]
```

## 5. The daily job run

```mermaid
flowchart TD
    A(["06:30 India time, or an administrator"]) --> B{"A task already running?"}
    B -- Yes --> X(["Skip"])
    B -- No --> C["Read each company's feed"]
    C --> D{"Feed answered?"}
    D -- "Board is gone" --> E["Close its jobs"]
    D -- "Temporary error" --> F["Keep its jobs, note the error"]
    D -- Yes --> G["Add new, update known, close missing"]
    E --> H["Extract skills of new and changed jobs"]
    F --> H
    G --> H
    H --> I["Measure demand per role, update weights"]
    I --> K(["Send weights to the ML service"])
```

## 6. Training a model

```mermaid
flowchart TD
    A(["Prepare and label data on Google Cloud"]) --> B["Fine-tune the teacher"]
    B --> C["Distil the student"]
    C --> D["Score both through the app's parser"]
    D --> E{"Better than the model in use?"}
    E -- No --> F(["Keep the current model"])
    E -- Yes --> G["Upload to the bucket, change the pin and engine version"]
```

This is done by hand; `ml-service/training/README.md` has the steps.

## Related documents

[Data flow](dfd.md) · [Low-level design](lld.md) · [Database schema](database-schema.md)
