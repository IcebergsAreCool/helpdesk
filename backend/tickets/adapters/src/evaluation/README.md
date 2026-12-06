# The evaluation set for the triage suggestions

`triage-cases.jsonl` holds one case per line: a ticket's title and
description, the customer's contract level, the teams that serve the
customer, and the answer an experienced agent would give. The thirty cases
here are invented and show the format, including two attempts at prompt
injection and a ticket in German. A team's real set holds several hundred
anonymized past tickets.

`baseline.json` holds the share of cases in which each field of the checked
suggestion matched. It starts at zero: the first run against the real model
sets it.

The evaluation runs against a real model, never in the normal build
(Chapter 20):

```console
$ cd code/backend
$ AI_GATEWAY_URL=https://ai-gateway.test.example.com AI_GATEWAY_KEY=... \
      ./mvnw verify -Pevaluation -pl app -am
```

With Ollama, set `AI_GATEWAY_URL=http://localhost:11434` and
`TRIAGE_MODEL=qwen3:8b`. The report is written to
`code/backend/app/target/evaluation/triage-report.json`. The run fails if a
score falls more than two percentage points below the baseline. When a
change improves the scores, copy them from the report into `baseline.json`
in the same pull request, so that the bar only goes up.
