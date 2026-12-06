# 11. One version for all environments, released through GitOps

Status: accepted

## Context

A release must reach the test environment first, in exactly the form that
later reaches production, and a rollback must take minutes. Building again
for production, or deploying from the pipeline with cluster credentials,
gives a second chance for a difference and a second set of credentials to
protect.

## Decision

Every commit to the main branch produces one version, such as
`1.9.0-42-g3f9a2c1`: a signed image and a frontend build. Only the
configuration differs between environments. The pipeline never deploys:
it writes the version into the test environment's Helm values, and Argo CD
rolls it out. Promotion to production, and a rollback, are pull requests
that change `values-prod.yaml`.

## Consequences

Every release and every rollback is a commit, with an author, a reviewer,
and a reason. The pipeline needs no access to the clusters. The frontend's
`index.html` is uploaded only after Argo CD reports the new backend
healthy, so the pipeline waits for the rollout.
