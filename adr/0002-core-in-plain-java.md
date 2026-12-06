# 2. A core in plain Java, adapters in Quarkus

Status: accepted

## Context

The business rules of the helpdesk, such as who may close a ticket and when
a deadline is missed, will outlive several versions of Quarkus, Hibernate,
and the AI libraries. If they are written with framework annotations and
entity classes, every framework update touches them, and testing them needs
a running application.

## Decision

Each module's `core` is plain Java 25: records, sealed types, use case
services, and the ports they need, without any framework dependency. The
`adapters` module implements the ports with Quarkus: REST, MCP, Kafka,
Hibernate, S3, and LangChain4j. Use cases receive their collaborators
through constructors; CDI producers in the adapters create them. The core
maps nothing: the persistence adapters map between entities and the
domain.

## Consequences

The core is tested with plain JUnit in milliseconds, with in-memory ports.
Framework updates stay in the adapters. The price is mapping code in every
persistence adapter and a producer for every use case. Contract tests run
the same tests against the in-memory and the real adapter, so that both
behave alike.
