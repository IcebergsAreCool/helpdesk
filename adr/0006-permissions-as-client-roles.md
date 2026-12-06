# 6. Permissions as Keycloak client roles, business rules in the core

Status: accepted

## Context

The identity and access management team runs Keycloak for the company and
manages who may do what in every application. The helpdesk has rules of two
kinds: whether someone may resolve tickets at all, and whether this agent
may resolve this ticket, which depends on the team the ticket is assigned
to. Keycloak Authorization Services could hold both, but then the business
rules would live in an administration console instead of the code.

## Decision

Each permission is a small client role of the `helpdesk` client, such as
`ticket:resolve`. Job roles, such as support agent, are composite roles that
bundle permissions, and groups grant job roles. Quarkus checks a permission
on every REST endpoint and MCP tool with `@RolesAllowed`, which an
architecture test enforces. Rules that depend on business data stay in the
core, which receives the user's permissions as an `Actor`. The roles,
groups, and clients are Terraform code in this repository, applied by the
identity team's pipeline.

## Consequences

Access is managed in one place, by the people who manage it for every other
application. The business rules are tested like any other code. A new
permission needs a Terraform change and a release of the helpdesk.
