# Architecture decision records

One short Markdown file per decision, numbered in the order the decisions
were made (Chapters 10 and 24). A record is never rewritten: when a decision
changes, a new record replaces it, and the old one's status says by which.

| No. | Decision | Status |
| --- | --- | --- |
| 1 | [A modular monolith with four business modules](0001-modular-monolith.md) | accepted |
| 2 | [A core in plain Java, adapters in Quarkus](0002-core-in-plain-java.md) | accepted |
| 3 | [One schema and one database user per module](0003-schema-per-module.md) | accepted |
| 4 | [Events between modules through Kafka and an outbox](0004-events-through-kafka-and-outbox.md) | accepted |
| 5 | [Local copies instead of calls between modules](0005-local-copies.md) | accepted |
| 6 | [Permissions as Keycloak client roles, business rules in the core](0006-permissions-as-client-roles.md) | accepted |
| 7 | [The React app logs in through the backend](0007-backend-for-frontend.md) | accepted |
| 8 | [The OpenAPI description is the contract](0008-openapi-contract.md) | accepted |
| 9 | [AI through the company's AI gateway, behind ports, reviewed by people](0009-ai-behind-ports.md) | accepted |
| 10 | [The JVM, not a native image](0010-jvm-not-native.md) | accepted |
| 11 | [One version for all environments, released through GitOps](0011-one-version-gitops.md) | accepted |
