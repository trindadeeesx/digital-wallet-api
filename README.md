# Digital Wallet API

[![CI](https://github.com/trindadeeesx/digital-wallet-api/actions/workflows/ci.yml/badge.svg)](https://github.com/trindadeeesx/digital-wallet-api/actions/workflows/ci.yml)
[![API docs](https://img.shields.io/badge/API%20docs-OpenAPI-85ea2d)](https://trindadeeesx.github.io/digital-wallet-api/)

A wallet API that moves money **correctly**: under concurrent requests, client retries and
partial failures. Accounts, deposits and transfers are recorded in a double-entry ledger,
every write is idempotent, and events leave through a transactional outbox.

**[API reference](https://trindadeeesx.github.io/digital-wallet-api/)**, generated from the
running application in CI.

## Problems it solves

| Problem | How it is handled | Proven by |
|---|---|---|
| Two requests spend the same balance | Both accounts are locked with `SELECT … FOR UPDATE` before the balance is read. A `CHECK` constraint keeps customer balances from going negative even if the code had a bug. | 50 concurrent transfers against a balance for 10: exactly 10 succeed |
| A → B and B → A at the same time deadlock | Accounts are always locked in id order, so both transactions queue on the same row. | 60 opposite transfers at once, no deadlock, totals unchanged |
| The client times out and retries: money moves twice | `Idempotency-Key` header. A PostgreSQL advisory lock per key serializes duplicates; the second one replays the stored result (`200`, `Idempotent-Replayed: true`). | 20 identical requests at once: one transfer, one debit |
| The same key is reused for another payment | The request fingerprint (SHA-256 of kind, accounts and amount) must match, otherwise `409 IDEMPOTENCY_KEY_REUSED`. | Unit and integration tests |
| Balance and history disagree | Double-entry ledger: each operation writes a debit and a credit of the same size, with the balance after it. Deposits come from a cash-in system account, so the whole ledger sums to zero. | Ledger sum per account equals its balance; global sum is zero |
| The transfer commits but the notification is lost (or the reverse) | Transactional outbox: the `TransferCompleted` event is written in the same transaction and relayed afterwards with `FOR UPDATE SKIP LOCKED`, retries and an attempt limit. | Failed delivery is retried; a rolled-back transfer leaves no event |
| Rounding errors | Money is stored as whole cents (`BIGINT`); amounts with fractions of a cent are rejected, not rounded. | `MoneyTest` |

## Architecture

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant API as Wallet API
    participant DB as PostgreSQL
    participant R as Outbox relay
    participant B as Broker / webhook

    C->>API: POST /transfers (Idempotency-Key)
    API->>DB: BEGIN
    API->>DB: pg_advisory_xact_lock(key)
    API->>DB: replay if the key was already used
    API->>DB: lock payer and payee (id order)
    API->>DB: update balances, insert transfer,<br/>2 ledger entries, outbox event
    API->>DB: COMMIT
    API-->>C: 201 Created
    loop every second
        R->>DB: claim pending events (SKIP LOCKED)
        R->>B: publish TransferCompleted
        R->>DB: mark published, or record the error for a retry
    end
```

Packages are organized by feature: `account`, `transfer`, `ledger`, `outbox`, plus `web`
(controllers, DTOs, RFC 9457 error handling) and `shared` (`Money`, error types).

## Stack

Java 21 · Spring Boot 4 · Spring Data JPA · PostgreSQL 16 · Flyway · springdoc-openapi ·
JUnit 5 · Testcontainers · Docker Compose · GitHub Actions

## Run it

Only Docker is needed:

```bash
docker compose up --build
```

Then, on `http://localhost:8080`:

```bash
# Open two accounts
curl -s -X POST localhost:8080/api/v1/accounts -H 'Content-Type: application/json' \
  -d '{"holderName":"Maria Souza","document":"39053344705","email":"maria@example.com","type":"PERSONAL"}'
curl -s -X POST localhost:8080/api/v1/accounts -H 'Content-Type: application/json' \
  -d '{"holderName":"Café da Praia","document":"11222333000181","email":"cafe@example.com","type":"MERCHANT"}'

# Deposit, then pay the shop. Run the transfer twice: the second call is a replay.
curl -s -X POST localhost:8080/api/v1/deposits -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: 6f1c2f0e-deposit-1' -d '{"accountId":"<maria-id>","amount":100.00}'
curl -i -X POST localhost:8080/api/v1/transfers -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: 6f1c2f0e-order-42' -d '{"payerId":"<maria-id>","payeeId":"<cafe-id>","amount":25.50}'

# Balance and statement
curl -s localhost:8080/api/v1/accounts/<maria-id>
curl -s localhost:8080/api/v1/accounts/<maria-id>/statement
```

## Tests

```bash
./mvnw verify
```

Integration tests boot the application against a real PostgreSQL through Testcontainers.
Without Docker on the machine they are skipped; CI always runs them, then builds the image,
starts the Compose stack and checks `/actuator/health`.

## Scope

Authentication is out of scope on purpose: the project focuses on money movement. The
default event publisher logs events; a broker client only needs to implement
`EventPublisher`.
