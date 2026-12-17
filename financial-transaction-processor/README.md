# Concurrent Financial Transaction Processor

A Java 21 application that processes financial transactions asynchronously while maintaining account balance consistency under concurrent workloads.

The project demonstrates practical concurrency management, thread safety, idempotency, and clean separation of responsibilities using a lightweight hexagonal architecture.

## Tech Stack

- Java 21
- Spring Boot 4.2.0
- Maven
- JUnit 5
- Mockito
- AssertJ

## Features

- Create accounts with an initial balance and currency.
- Submit credit and debit transactions for asynchronous processing.
- Retrieve transaction details and processing status.
- Idempotent transaction submission using a unique transaction ID.
- Prevent concurrent debits from producing negative balances.
- Process transactions concurrently across different accounts.
- Serialize transaction processing for the same account.
- Use a bounded `ArrayBlockingQueue` to control pending workloads.
- Handle queue saturation and worker failures explicitly.
- Support graceful shutdown of the processing executor.

## Architecture

The application follows a pragmatic hexagonal architecture:

- **Domain:** Core account and transaction models, business rules, and state transitions.
- **Application:** Use cases and ports defining the application's operations.
- **Infrastructure:** In-memory repositories and asynchronous transaction processing.
- **API:** REST controllers, request/response DTOs, and exception handling.

The domain layer is independent of Spring and infrastructure concerns.

## Concurrency Design

The transaction processor uses a configurable `ThreadPoolExecutor` backed by an `ArrayBlockingQueue`.

Concurrency is managed at the account level:

- Transactions belonging to the same account are processed sequentially.
- Transactions belonging to different accounts can be processed in parallel.
- Account balance updates are protected against concurrent modifications.
- Transaction IDs are registered atomically to prevent duplicate submissions.

This approach allows concurrent processing without sacrificing financial consistency.

## Transaction Lifecycle

Transactions follow these states:

| Status | Description |
|---|---|
| `PENDING` | Transaction has been accepted for processing. |
| `PROCESSING` | A worker is processing the transaction. |
| `COMPLETED` | Transaction was successfully applied. |
| `REJECTED` | Transaction could not be applied due to a business rule. |
| `FAILED` | Transaction processing failed due to a technical error or queue rejection. |

## Running the Application

### Requirements

- JDK 21
- Maven (or use the included Maven Wrapper)

### Start the application

From the project directory:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

## API Usage

The application exposes REST endpoints for account management and asynchronous transaction processing.

**Base URL:** `http://localhost:8080`

### 1. Create an Account

Creates an account with an initial balance and currency.

**Endpoint:** `POST /api/accounts`

```bash
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{
    "accountId": "ACC-001",
    "initialBalance": 1000.00,
    "currency": "USD"
  }'
```

**Response:** `201 Created`

```json
{
  "accountId": "ACC-001",
  "balance": 1000.00,
  "currency": "USD"
}
```

### 2. Submit a Credit Transaction

Submits an asynchronous credit transaction.

**Endpoint:** `POST /api/transactions`

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "TX-001",
    "accountId": "ACC-001",
    "type": "CREDIT",
    "amount": 250.00,
    "currency": "USD"
  }'
```

**Response:** `202 Accepted`

```json
{
  "transactionId": "TX-001",
  "accountId": "ACC-001",
  "type": "CREDIT",
  "amount": 250.00,
  "currency": "USD",
  "status": "PENDING"
}
```

The initial status may change as the background processor handles the transaction.

### 3. Submit a Debit Transaction

Submits an asynchronous debit transaction.

**Endpoint:** `POST /api/transactions`

```bash
curl -X POST http://localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId": "TX-002",
    "accountId": "ACC-001",
    "type": "DEBIT",
    "amount": 100.00,
    "currency": "USD"
  }'
```

**Response:** `202 Accepted`

The transaction is processed asynchronously. A debit that would result in a negative balance is rejected.

### 4. Get Transaction Status

Retrieves the current state of a transaction.

**Endpoint:** `GET /api/transactions/{transactionId}`

```bash
curl http://localhost:8080/api/transactions/TX-001
```

**Example response:**

```json
{
  "transactionId": "TX-001",
  "accountId": "ACC-001",
  "type": "CREDIT",
  "amount": 250.00,
  "currency": "USD",
  "status": "COMPLETED"
}
```

Possible transaction statuses as described in the "Transaction Lifecycle" section.

### 5. Get Account Balance

Retrieves the current account balance.

**Endpoint:** `GET /api/accounts/{accountId}/balance`

```bash
curl http://localhost:8080/api/accounts/ACC-001/balance
```

**Example response:**

```json
{
  "accountId": "ACC-001",
  "balance": 1150.00,
  "currency": "USD"
}
```

### Notes

- Transaction submission is asynchronous. Use the transaction status endpoint to track processing.
- The `transactionId` is the idempotency key. Reusing an existing ID does not create a new transaction.
- Transaction amounts must be positive.
- Transaction currency must match the account currency.
- Account balances cannot become negative.

## Running Tests

Execute the complete test suite with:

```bash
./mvnw clean verify
```

The tests cover domain rules, service behavior, repository operations, REST endpoints, and concurrent transaction processing.

Concurrency tests use synchronization primitives such as `CountDownLatch` to coordinate execution deterministically.

## Design Scope

This implementation intentionally uses in-memory persistence and a single application instance.

Distributed coordination, external databases, message brokers, automatic retries, authentication, and microservice infrastructure are outside the scope of this project.