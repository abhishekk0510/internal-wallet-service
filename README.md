# Internal Wallet Service (Java 21 + PostgreSQL 16.3)

## Run (local PostgreSQL)
1) Create DB/user (example):
```sql
CREATE DATABASE walletdb;
CREATE USER wallet WITH PASSWORD 'wallet';
GRANT ALL PRIVILEGES ON DATABASE walletdb TO wallet;
```

2) Configure DB in `src/main/resources/application.yml` OR set env vars:
```bash
export DB_URL=jdbc:postgresql://localhost:5432/walletdb
export DB_USER=wallet
export DB_PASSWORD=wallet
```

3) Start:
```bash
mvn clean spring-boot:run
```

Health:
- http://localhost:8080/actuator/health

## Seeded Users
- Alice: aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa
- Bob: bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb

## Example calls
Balances:
```bash
curl http://localhost:8080/api/v1/wallets/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa/balances
```

Topup:
```bash
curl -X POST http://localhost:8080/api/v1/transactions/topup \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: topup-001" \
  -d '{"userId":"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa","assetCode":"GOLD","amount":25,"paymentRef":"PAY_123"}'
```
