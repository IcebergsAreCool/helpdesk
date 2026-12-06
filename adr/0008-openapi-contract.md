# 8. The OpenAPI description is the contract

Status: accepted

## Context

Two clients use the helpdesk's REST API: its own React app, released
together with the backend, and partner systems, released on their own
schedule. A change that breaks a partner is found today only when the
partner calls.

## Decision

The OpenAPI description in `code/api/helpdesk-api.yaml` is committed. The
backend generates it from its endpoints, and a test fails when the
generated description differs from the committed one, so every change to
the API is visible in the pull request. The frontend generates its types
from the same file. The pipeline compares the partner API with the last
release using oasdiff and fails on breaking changes; the frontend API may
change, because both sides are released together.

## Consequences

The API is reviewed as a contract, not discovered from the code. Partners
get only compatible changes, or a new version. Every API change touches
one more file, and fields that may be missing must say so in the code.
