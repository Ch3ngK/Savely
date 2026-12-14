# Understanding Savely's architecture

[Back to the README](../README.md#architecture)

Savely is a learning project built around a single Spring Boot application, PostgreSQL, and an Expo / React Native demo. The design keeps the request path short enough to follow while still exposing the database and concurrency decisions behind a payment API.

## One application, distinct responsibilities

The backend groups code by feature: `paymentintents`, `users`, and `health`. Within a feature, controllers handle HTTP requests, services implement behavior, and repositories handle persistence. This makes it possible to study one feature without navigating separate deployed services.

| Layer | Responsibility | Start reading here |
| --- | --- | --- |
| Mobile client | Collect an amount, call the API, and show the result. | [App.tsx](../mobile/App.tsx), [payment API client](../mobile/src/api/paymentIntents.ts) |
| HTTP boundary | Map routes and validate request bodies. | [PaymentIntentController](../backend/src/main/java/com/savely/paymentintents/PaymentIntentController.java), [CreatePaymentIntentRequest](../backend/src/main/java/com/savely/paymentintents/CreatePaymentIntentRequest.java) |
| Application behavior | Create intent records and decide how to handle keyed retries. | [PaymentIntentService](../backend/src/main/java/com/savely/paymentintents/PaymentIntentService.java) |
| Persistence | Read records and perform the atomic idempotent insert. | [PaymentIntentRepository](../backend/src/main/java/com/savely/paymentintents/PaymentIntentRepository.java), [PaymentIntentEntity](../backend/src/main/java/com/savely/paymentintents/PaymentIntentEntity.java) |
| Schema | Define tables, uniqueness, checks, and the user foreign key. | [Flyway migrations](../backend/src/main/resources/db/migration) |
| API errors | Translate request-validation and idempotency exceptions into error responses. | [GlobalExceptionHandler](../backend/src/main/java/com/savely/common/error/GlobalExceptionHandler.java) |

The health controller is a separate, static HTTP check. It does not query PostgreSQL.

## Payment intents: give the operation an identity

A payment intent records a requested amount and currency under a stable UUID. Savely stores that ID with a creation timestamp and a `CREATED` status, so a caller can retrieve the record later.

This introduces the idea of a payment lifecycle, but only its initial state exists today. Authorization, capture, failure, refunds, and settlement have not been implemented. Creating an intent does not reserve funds or transfer money.

## Idempotency: recover from an uncertain response

Imagine a client sends a request for SGD 20.00. The server saves it, but the network drops the response. The client cannot tell whether creation succeeded. Sending a new unkeyed request would create a second intent.

An `Idempotency-Key` identifies the intended operation across retries. In Savely, a matching retry returns the stored intent instead of inserting a second record.

```mermaid
sequenceDiagram
    autonumber
    participant C as API client
    participant A as Controller + service
    participant D as PostgreSQL

    C->>A: POST intent (key K, SGD 20.00)
    A->>A: Validate request and key
    A->>D: INSERT ... ON CONFLICT DO NOTHING
    D-->>A: Insert completes
    A->>D: Find intent by key K
    D-->>A: Stored intent
    A->>A: Compare amount and currency
    A--xC: 201 response is lost on the network

    C->>A: Retry POST (same K, same payload)
    A->>D: INSERT ... ON CONFLICT DO NOTHING
    D-->>A: Existing key, no new row
    A->>D: Find intent by key K
    D-->>A: Original stored intent
    A->>A: Compare amount and currency
    A-->>C: 201 with original ID and timestamp

    C->>A: POST (same K, different valid amount)
    A->>D: Insert if absent, then read by K
    D-->>A: Original stored intent
    A-->>C: 409 IDEMPOTENCY_CONFLICT
```

This diagram illustrates a caller that supplies keys; the current mobile demo does not yet do so.

### Why the database participates

A lookup followed by an ordinary insert leaves a race: two requests can both see that a key is absent, then both try to create a record. An in-memory check also cannot coordinate separate backend processes.

Savely uses a PostgreSQL unique constraint on `idempotency_key` and an atomic `INSERT ... ON CONFLICT ON CONSTRAINT ... DO NOTHING`. PostgreSQL resolves competing inserts. The service then reads the stored row and compares the request's amount and currency before returning it.

The insert runs in a repository transaction; the subsequent read is a separate repository operation. This is a database-backed guarantee about intent creation for a supplied key, not a guarantee that every future payment side effect will happen exactly once.

See the [concurrency test](../backend/src/test/java/com/savely/paymentintents/PaymentIntentConcurrencyTests.java): two workers start together with the same key, receive equal results, and leave one matching database row.

### Current retry contract

- No key: every valid POST creates a new intent.
- New key: create and return an intent.
- Existing key with matching amount and currency: return the stored intent.
- Existing key with a different valid payload: return `409 IDEMPOTENCY_CONFLICT`.
- Blank key or key longer than 128 characters: return `400 INVALID_IDEMPOTENCY_KEY`.

Keys are global, have no expiration policy, and are not scoped to a user. Matching retries return `201`, just like initial creation. The stored response fields are reused; this implementation does not cache arbitrary HTTP responses or failed requests. Request-body validation happens before the service's retry logic.

## Money and validation

Savely accepts positive SGD amounts with up to 12 integer digits and two fractional digits. Java `BigDecimal` and PostgreSQL `NUMERIC(14, 2)` preserve decimal amounts without using binary floating-point arithmetic in the backend. The service normalizes amounts to two decimal places without rounding.

The mobile demo currently converts text to a JavaScript `number`; the backend remains responsible for enforcing the API's amount constraints. A useful future exercise is reviewing the representation of money across the entire client/server boundary.

Validation exists at two levels:

- **API:** Jakarta Bean Validation checks amount and currency before service execution.
- **Database:** check constraints enforce the allowed amount range, currency, and status; a unique constraint protects keyed creation.

These boundaries complement each other. Request validation provides useful feedback, and database constraints preserve invariants for writes that reach storage.

## Schema evolution and users

Flyway applies versioned migrations on startup. Hibernate uses `ddl-auto=validate`, so it checks entity mappings rather than generating the schema.

| Migration | Change |
| --- | --- |
| V1 | Create payment intents with amount, currency, and status checks. |
| V2 | Add the optional, unique idempotency key. |
| V3 | Create users with a non-blank display-name constraint. |
| V4 | Add a nullable user foreign key to payment intents with `ON DELETE RESTRICT`. |

V4 introduces the user relationship in the database. Payment requests require `userId`; the service checks that the user exists, and both JPA saves and atomic inserts persist the owner. Responses include `userId`, and keyed retries must match the stored owner as well as the amount and currency. Legacy rows can retain a null owner. User creation is a separate endpoint; it does not establish an authenticated identity.

## Questions to explore next

The current design leaves room for focused learning exercises:

- How should an intent be linked to a user, and how should retry keys be scoped once ownership exists?
- What transitions should a simulated authorization lifecycle allow?
- If two payments race against the same spending limit, what must be checked and updated in one transaction?
- How should a mobile client retain a key after a timeout and create a new one for a new operation?
- How would authentication and authorization change who may read an intent?

These are design questions for future contributions. The current code does not include spending-limit enforcement, a ledger, payment-provider integrations, webhooks, or real money movement.
