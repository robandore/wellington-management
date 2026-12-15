# AGENTS.md

## Project Overview

Build a small **Concurrent Financial Transaction Processor** using Java 21 and Spring Boot.

The goal is to demonstrate senior-level engineering skills through a practical example of concurrent financial transaction processing, with a focus on correctness, thread safety, idempotency, and clean design.

Keep the implementation small and achievable within approximately 6 hours.

## Tech Stack

- Java 21
- Spring Boot 4.2.0
- Maven
- Spring Web
- Jakarta Validation
- JUnit 5, Mockito, AssertJ
- In-memory persistence

Do not use Lombok.

## Architecture

Follow a pragmatic **Hexagonal Architecture (Ports and Adapters)**.

Use this package structure:

```text
com.rod.financialprocessor
├── domain
│   ├── model
│   └── exception
├── application
│   ├── port
│   │   ├── input
│   │   └── output
│   └── service
├── infrastructure
│   ├── persistence
│   │   └── memory
│   └── concurrency
├── api
│   ├── controller
│   ├── dto
│   └── exception
└── config
```

Architecture rules:

- Domain must not depend on Spring or infrastructure.
- Application defines and orchestrates use cases.
- Application ports define the boundaries with external components.
- Infrastructure implements output ports.
- API exposes input ports through REST endpoints.
- Keep controllers thin and use constructor injection.
- Introduce abstractions only when they provide real value.

## Core Requirements

The application must support:

- Creating accounts with an initial balance and currency.
- Submitting CREDIT and DEBIT transactions asynchronously.
- Retrieving transaction details and processing status.
- Preventing duplicate transactions using transaction IDs.
- Maintaining consistent account balances during concurrent processing.
- Rejecting debits that would result in negative balances.

Transaction statuses:

`PENDING`, `PROCESSING`, `COMPLETED`, `REJECTED`, `FAILED`.

## Concurrency

- Use a configurable thread pool with a bounded queue.
- Handle concurrent transactions safely.
- Guarantee idempotency when duplicate requests arrive simultaneously.
- Allow transactions belonging to different accounts to execute concurrently.
- Handle queue rejection and worker failures explicitly.
- Support graceful shutdown.

Keep concurrency concerns outside the domain layer.

## Financial Rules

- Use `BigDecimal` for monetary values.
- Transaction amounts must be positive.
- Transaction currency must match the account currency.
- Rejected transactions must not modify balances.
- Account balances must never become negative.

## Testing

Prioritize tests for:

- Successful credits and debits.
- Insufficient funds.
- Invalid amounts.
- Duplicate transaction IDs.
- Concurrent duplicate submissions.
- Concurrent debits against the same account.
- Parallel processing across different accounts.
- Thread pool rejection.

Use deterministic concurrency tests with `CountDownLatch`, `CyclicBarrier`, or other appropriate synchronization utilities. Do not rely on `Thread.sleep()`.

## Engineering Guidelines

- Prefer readable, maintainable, production-quality code.
- Avoid unnecessary abstractions, dependencies, and design patterns.
- Keep business rules in the domain layer.
- Keep infrastructure details out of application and domain logic.
- Document significant technical decisions in the README.
- Do not implement functionality outside the agreed scope without asking first.

## Out of Scope

Do not implement:

- Kafka or other messaging platforms.
- AWS or cloud infrastructure.
- External databases.
- Redis or distributed locking.
- Authentication or authorization.
- Microservices or distributed transaction management.

## Definition of Done

- Application starts successfully.
- Required REST endpoints work.
- Transactions are processed concurrently and safely.
- Idempotency and financial rules are enforced.
- Automated tests cover critical business and concurrency scenarios.
- README explains architecture, design decisions, setup, and API usage.