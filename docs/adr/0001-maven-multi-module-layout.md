# 0001. Maven multi-module layout

Date: 2026-12-28
Status: Accepted

## Context

EventRelay consists of two applications that are deployed separately and communicate through Kafka: an API that accepts events and a worker that enriches and delivers them. Both need the event lifecycle rules (`Event`, `EventStatus`) and the payload types.

Today everything lives in a single Maven module with Spring on the classpath. The domain is plain Java only by convention: nothing prevents someone from adding `@Entity` or `@Service` to `Event`. Spring Data JPA and Kafka are about to be added, so the split is cheaper now than later.

## Options considered

**A. Single module, separated by packages**
- Pro: simplest build. An ArchUnit test could enforce the package boundaries.
- Con: both applications share one classpath and one artifact, and boundaries are checked by a test rather than by the compiler.

**B. Multi-module with a shared `event-domain` module**
- Pro: the domain cannot use Spring or JPA, because they are not on its classpath. Lifecycle rules exist in one place.
- Con: both applications are coupled to the same domain code, which can hide the fact that a domain change may also change the Kafka message format.

**C. Multi-module without a shared domain**
- Pro: the applications share only the message format and can evolve independently.
- Con: the lifecycle rules and payload validation are duplicated and can drift apart. That independence matters mostly when separate teams own the services, which is not the case here.

## Decision

Option B, with three modules:

| Module | Contents | Depends on |
|---|---|---|
| `event-domain` | `Event`, statuses, payloads, domain exceptions; plain Java | nothing |
| `event-api` | REST API, event submission and status queries | `event-domain` |
| `enrichment-worker` | Kafka consumer, enrichment, downstream delivery | `event-domain` |

`org.eventrelay.enrichment` moves to `enrichment-worker`, because the API never enriches events. `event-api` and `enrichment-worker` never depend on each other.

`event-domain` is a library packaged into both applications, not a deployable service.

## Consequences

Positive:
- Framework code in the domain fails to compile unless a dependency is added explicitly to its `pom.xml`, which is visible in review.
- A new payload type breaks the exhaustive `switch` in `EnrichmentDispatcher` at build time until it is handled.

Negative:
- The shared module guarantees source compatibility, not compatibility between deployed versions. If the API publishes a new event type while an old worker is running, the worker cannot process it.
- Message format changes must therefore be backward compatible, and support for a new event type must be deployed to the worker before the API.
- JPA entities cannot live in the domain, so persistence needs separate classes and mapping code.
- The build has more configuration than a single module.

Not decided here: where the JPA entities and Flyway migrations live. This will be settled when persistence is introduced.
