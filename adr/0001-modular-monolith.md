# 1. A modular monolith with four business modules

Status: accepted

## Context

The helpdesk serves one company's support departments. It has four areas of
the business with their own language and rules: customers and contracts,
tickets, teams and routing, and service levels. One team builds it.
Microservices would give each area its own deployment, but they
would also give the team four pipelines, network calls that can fail
between every pair of areas, and distributed transactions it does not need.
A single application without inner borders would be simpler at first, and
tangled within a year.

## Decision

Build one Quarkus application with four business modules, Customers,
Tickets, Teams, and Service levels, plus a small shared kernel. Each module
is a pair of Maven modules, `core` and `adapters`. Modules never use each
other's classes; they exchange events (record 4) and keep local copies of
what they need from each other (record 5). ArchUnit tests in `app` keep
these borders.

## Consequences

One image, one pipeline, and one deployment. A change that touches two
modules is one pull request. The borders are as strict as between services,
so a module can later become its own service without a rewrite, which
Chapter 24 does for Service levels. The shared kernel is shared by every
module and must stay small.
