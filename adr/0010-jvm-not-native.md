# 10. The JVM, not a native image

Status: accepted

## Context

Quarkus can compile the helpdesk into a native executable that starts in
well under a second and uses less memory. The helpdesk runs all day, with
at least two instances, under a steady load.

## Decision

The helpdesk runs on the JVM, in an image built with Jib on the company's
approved Java base image. A native image would buy faster starts, which do
not matter here, at the price of longer builds, lower throughput under
constant load, and fewer tools for diagnosis.

## Consequences

Builds take about a minute, and the usual JVM tools work in production.
Startup takes a few seconds, which the readiness probe covers. Java 25's
ahead-of-time cache may narrow the gap; that is worth measuring before a
new record changes this one.
