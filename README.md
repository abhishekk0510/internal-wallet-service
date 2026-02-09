# Internal Wallet Service

A Spring Boot–based internal wallet system that supports multiple asset types,
ledger-based accounting, idempotent transactions, and concurrency-safe balance updates.

This project is built as part of a backend assignment and is designed to be
simple to run locally, with no paid services required.

---

## Tech Stack

- Java 21
- Spring Boot
- PostgreSQL 16
- Flyway (DB migrations & seed data)
- Swagger / OpenAPI
- Maven
- Docker (optional, for DB)

---

## Key Features

- Wallet balances per user and asset (GOLD, DIAMONDS, POINTS)
- Transaction types:
  - Topup
  - Bonus
  - Spend
- Double-entry ledger system:
  - Each transaction creates one ledger entry and two postings (debit + credit)
- Idempotency using `Idempotency-Key` header to prevent duplicate processing
- Concurrency-safe balance updates using row-level locking
- Swagger UI for API testing
- Automatic database migrations and seed data using Flyway

---

## High-Level Design

- **Wallet** represents an owner (USER or SYSTEM)
- **Account** represents a wallet + asset combination
- **account_balance** stores the current balance
- **ledger_entry** stores transaction metadata
- **ledger_posting** stores debit/credit entries
- **idempotency_record** ensures retry-safe operations

All monetary changes are applied through the ledger to ensure correctness and auditability.

---

## How to Run (Fastest Way – Docker DB)

### Prerequisites
- Java 21
- Maven
- Docker

### Steps
```bash
docker compose up -d
mvn spring-boot:run
