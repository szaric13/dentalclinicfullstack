# 1. Modular monolith instead of microservices

**Status:** accepted

**Context.** The code was layered by type (`controller`, `service`, `model`), so every feature was spread over the
whole project and anything could call anything. One clinic, one developer, one database.

**Decision.** One deployable application, packaged by feature. Modules talk through services and Spring events.
ArchUnit fails the build on dependency cycles, controllers that use repositories, or entities in controller signatures.

**Alternatives.** Microservices: booking needs doctor, patient, service and appointment in one transaction. Splitting
them replaces a row lock with a distributed protocol and adds deployment, tracing and network failures, with no
scaling need to pay for it. Separate Maven modules: stronger boundaries, but more build overhead than this size needs.

**Consequences.** Everything scales and deploys together. `notification` depends only on events, so it is the
obvious part to split off if that is ever needed.
