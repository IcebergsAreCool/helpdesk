# 9. AI through the company's AI gateway, behind ports, reviewed by people

Status: accepted

## Context

The helpdesk suggests a category, priority, and team for each new ticket,
and finds similar solved tickets. Models change every few months, their
answers can be wrong, and the company does not want provider keys in every
application or customer data with every provider.

## Decision

The core defines what it needs as ports, such as a triage that returns a
proposal; adapters implement them with Quarkus LangChain4j. The core checks
every answer against its own rules and treats it as a suggestion, which an
agent accepts or rejects. All model calls go through the company's AI
gateway, which holds the keys, chooses the model, and limits tokens; the
helpdesk never calls a provider directly. Embeddings of solved tickets are
stored with pgvector in the Tickets schema, not in a separate vector
database. Routing never depends on the model: the Teams module assigns
every ticket by its own rules, and a suggestion only proposes a change.

## Consequences

When the model fails, the ticket has no suggestion, and the helpdesk
works as before, only less conveniently. Models can be
switched through configuration. Every model call is traced, and whether
agents accept suggestions shows how good the model is. Locally, Ollama
stands in for the gateway.
