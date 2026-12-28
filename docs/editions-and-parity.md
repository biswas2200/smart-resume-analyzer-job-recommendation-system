# Result determinism

Why the same resume gives the same scores, how to check it, and what is not proven yet. The
requirements are in [SRS §3.11](srs.md#311-core-engine-and-reproducible-results).

The file name comes from an earlier plan with several editions. There is now one product; the old
plan is [archived](archive/community-edition.md).

## 1. The promise and how it is kept

> The same resume and the same engine fingerprint give the same profile, ATS score, matches and
> gaps.

The advice text is not part of the promise, because Gemini may word it differently each time.

| Risk | What the code does |
|---|---|
| An LLM changes its mind | No LLM takes part in reading or scoring |
| A model changes silently | The NER model is pinned by the SHA-256 of its weights and the embedding model by its commit. The service refuses to start when our model's weights don't match |
| Computers calculate the last decimals differently | Scores are rounded to two decimals before sorting; ties go by name |
| Skill lists or roles change | A hash of the data files is part of the fingerprint |
| Learned weights change | Each weights snapshot has an id, also in the fingerprint |

Every analysis response contains the `engine_fingerprint`. `GET /health` returns the same one.

## 2. What is not proven yet

- **No golden suite.** No automated test runs the full pipeline on real resumes and compares the
  output with stored results.
- **One kind of processor.** Results have not been compared between processor types.
- **Not stored.** The fingerprint is in the ML service's response, but the backend does not save it
  with the resume.
- **One file is missing from the hash.** `domain_head.npz`, the field classifier's weights, is not
  part of the fingerprint.

## 3. Speed

The NER model reads only the Experience and Education sections. On 192 resumes the local pipeline
took about 1.2 s each, without the LLM. Skill vectors are calculated when needed and kept in memory
for roles; there is no precomputed table.

## 4. Cost

| Item | Cost |
|---|---|
| Reading and scoring | Only the server |
| Advice with `gemini-2.5-flash-lite` | About $0.00008 per analysis |
| Optional LLM reading, not used by any field | About $0.00028 more |
| Server, `e2-standard-2` | About ₹7 an hour while running |

The LLM figures were measured on 14 September 2026 with list prices. `ml-service/README.md` explains
how to repeat the measurement.

## 5. Fine-tuning

The NER model was trained on a Google Cloud GPU machine from `yashpwr/resume-ner-bert`, on 2,431
resumes: 100 with human labels and 2,331 labelled by Gemini. A smaller model, 40 % lighter, was
distilled from it and scored close to the full one. Numbers and method:
`ml-service/training/RESULTS.md`. The embedding model is used as published.

## 6. Research behind the design

| Source | What we took from it |
|---|---|
| [PyTorch reproducibility notes](https://docs.pytorch.org/docs/main/notes/randomness.html), [AVX512 issue](https://github.com/pytorch/pytorch/issues/155552) | Results can differ slightly between processors, so round before sorting |
| [Defeating nondeterminism in LLM inference](https://thinkingmachines.ai/blog/defeating-nondeterminism-in-llm-inference/) | LLM output changes with load and hardware, so keep it away from scores |
| [Same Input, Different Scores](https://arxiv.org/abs/2603.04417) | LLM judges disagree with themselves |
| [Resume-Matcher](https://github.com/srbhr/Resume-Matcher) | An open-source comparison for deterministic matching |
| [Semgrep editions](https://semgrep.dev/docs/semgrep-pro-vs-oss), [SonarQube](https://www.sonarsource.com/blog/sq-sc_guidance/) | The same engine and rules give the same findings |

## 7. Possible next steps

1. A golden suite in CI.
2. Saving the fingerprint with each analysis.
3. Adding `domain_head.npz` to the fingerprint.
4. Precomputed skill vectors and ONNX models, if speed becomes a problem.

## Related documents

[Architecture](architecture.md) · [Low-level design](lld.md) · [SRS](srs.md)
