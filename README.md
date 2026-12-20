# Transaction Tracker API

REST API to create, search and view payment transactions. Unusual transactions are flagged automatically using a few simple rules.

**Stack:** Java 17, Spring Boot 3, Spring Data JPA, MySQL, JUnit 5, Mockito

## Run it

With Docker (easiest):

```bash
docker compose up --build
```

Without Docker (needs Java 17, Maven and a local MySQL):

```bash
# defaults: root/root on localhost:3306, override with DB_URL, DB_USER, DB_PASSWORD
mvn spring-boot:run
```

API runs on `http://localhost:8080`.

## Endpoints

| Method | Path | What it does |
|--------|------|--------------|
| POST | `/api/transactions` | Create a transaction |
| GET | `/api/transactions/{id}` | Get one transaction |
| GET | `/api/transactions` | Search with filters, paginated |

Search filters (all optional): `accountId`, `type`, `status`, `flagged`, `minAmount`, `maxAmount`, `from`, `to` (ISO date-time), `page`, `size` (max 100). Newest first.

```bash
curl -X POST localhost:8080/api/transactions \
  -H "Content-Type: application/json" \
  -d '{"accountId":"ACC1001","amount":250000,"currency":"INR","type":"DEBIT","description":"Vendor payment"}'

curl "localhost:8080/api/transactions?flagged=true&type=DEBIT"
```

Errors come back as JSON with a status, message and (for validation) a `fieldErrors` map.

## Flagging rules

A transaction is flagged (with the reason stored) if any of these match. Limits are in `application.properties`.

1. Amount is at or above the limit (default 200000)
2. Account made 5 or more transactions in the last 10 minutes
3. Large round amount (50000 or more and a multiple of 10000)

Amounts are compared as-is, there is no currency conversion.

## Tests

```bash
mvn test
```

Unit tests for the rules and service (Mockito), and controller tests with MockMvc. No database needed for tests.

## Structure

```
controller/   REST endpoints
service/      business logic
repository/   JPA repo + search filters
rules/        flagging rules
model/        entity and enums
dto/          request/response objects
exception/    error handling
```
