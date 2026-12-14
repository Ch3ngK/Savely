<div align="center">

# Savely

### Learn how payment infrastructure works, one request at a time.

A hands-on learning project for aspiring software engineers.<br />
Trace a payment intent from a mobile screen to an API, a database, and a safe retry.

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![React Native and Expo](https://img.shields.io/badge/React_Native_%2B_Expo-20232A?style=flat-square&logo=react&logoColor=61DAFB)

[Why Savely](#why-savely-exists) · [Architecture](#architecture) · [Get started](#run-it-locally) · [Contribute](CONTRIBUTING.md)

</div>

---

## Why Savely exists

A payment button is easy to recognize. The engineering behind it is harder to see: what happens when a request times out, two retries arrive together, or an invalid amount reaches the database?

Savely was made to make those questions approachable. It gives aspiring software engineers a small, readable codebase where they can follow a request end to end, experiment with failure cases, and understand why payment systems need more than a successful HTTP response. Its longer-term direction is simulated payment infrastructure with spending-limit authorization.

**This is an educational simulation.** Today, Savely creates and retrieves payment-intent records; it does not charge cards or move money. Authentication, spending-limit enforcement, and payment processing are future work.

## Why open source?

The main reason is education: **to help aspiring software engineers learn how payment infrastructure is built.** Reading an implementation, questioning its tradeoffs, and improving it together should be part of that learning.

Developing Savely in the open lets learners:

- Connect concepts such as idempotency and concurrency to working code and tests.
- Explore the API, SQL migrations, and mobile client together.
- Practice collaboration through issues, code review, documentation, and small pull requests.
- Discuss the gaps between a learning project and a production payment system.

You do not need a fintech background to participate. A clearer explanation or a useful bug report can help the next person learn.

## What you can explore today

| Area | Implemented today |
| --- | --- |
| Payment intents | Create an intent in `SGD`, persist it, and retrieve it by UUID. |
| Safe retries | Supply an optional `Idempotency-Key`; matching retries return the stored intent, and conflicting requests return `409`. |
| Concurrency | A PostgreSQL unique constraint and atomic insert handle competing requests using the same key. |
| Money validation | Positive amounts, up to two decimal places, represented with Java `BigDecimal` and SQL `NUMERIC(14, 2)`. |
| Users | Create and persist a user with a display name. |
| Mobile demo | Check API health and create mock payment intents from an Expo / React Native app. |
| Database evolution | Flyway migrations create the schema and add constraints incrementally. |

Payment creation requires an existing user's `userId`, and responses include that owner. The schema keeps `payment_intents.user_id` nullable for legacy records. This checks user existence, not the caller's identity: authentication remains future work. The mobile demo still needs user-ID support and does not yet send idempotency keys.

## Architecture

Savely uses one Spring Boot backend with separate payment-intent and user features. Keeping the backend in a single application makes the full request path easier to read and run locally.

```mermaid
flowchart TB
    mobile["Mobile demo<br/>React Native + Expo"]
    client["API explorer<br/>curl / PowerShell / HTTP client"]

    subgraph api["Spring Boot API · Java 17"]
        health["Health controller"]
        controllers["Payment-intent / user controllers<br/>HTTP + request validation"]
        services["Services<br/>Creation + idempotency rules"]
        repositories["Repositories<br/>Spring Data JPA + native SQL"]
        flyway["Flyway<br/>Versioned SQL migrations"]
    end

    db[("PostgreSQL<br/>payment_intents + users<br/>Unique keys · checks · foreign key")]

    mobile -->|"Health check"| health
    mobile -->|"Create intent · JSON / HTTP"| controllers
    client -->|"Create / retrieve intents · create users"| controllers
    controllers --> services
    services --> repositories
    repositories -->|"Read / write"| db
    flyway -.->|"Migrate at startup"| db

    classDef clientStyle fill:#e0f2fe,stroke:#0284c7,color:#0c4a6e
    classDef appStyle fill:#ecfdf5,stroke:#059669,color:#064e3b
    classDef dataStyle fill:#f5f3ff,stroke:#7c3aed,color:#4c1d95
    class mobile,client clientStyle
    class health,controllers,services,repositories,flyway appStyle
    class db dataStyle
```

**Follow a request:** the controller validates the request, the service applies creation and retry rules, and the repository persists or retrieves the record. PostgreSQL enforces data constraints. Flyway applies schema changes at application startup; Hibernate validates the entity mappings against that schema.

### The concepts behind it

| Concept | Why it matters | How Savely demonstrates it |
| --- | --- | --- |
| Payment intent | A request to pay needs an identity and a recorded state before a larger payment lifecycle can be built. | A UUID, amount, currency, timestamp, and `CREATED` status. Creating the record does not execute a payment. |
| Idempotency | A client may lose a response and retry an operation that already succeeded. | The same key and matching amount/currency return the existing intent. Reusing that key with a different valid payload returns `409`. |
| Concurrency | Two requests can reach the server before either has finished. | A unique key plus `INSERT ... ON CONFLICT DO NOTHING` lets PostgreSQL arbitrate competing inserts. |
| Decimal money | Binary floating-point arithmetic can introduce rounding surprises. | The backend uses `BigDecimal`; the database stores a fixed-scale decimal. The current currency is `SGD` only. |
| Defense in depth | API validation and stored-data integrity solve related problems at different boundaries. | Request constraints reject bad input; database checks also enforce amount, currency, and status rules. |
| Schema migrations | Data structures evolve alongside application code. | Ordered Flyway SQL files document each schema change. |

For a retry sequence diagram, implementation links, and current design limits, read the [architecture walkthrough](docs/architecture.md).

## Run it locally

You will need **JDK 17**, **PostgreSQL**, and, for the optional mobile demo, **Node.js and npm**. The backend includes a Maven wrapper.

### 1. Get the code and prepare PostgreSQL

```sh
git clone https://github.com/Ch3ngK/Savely.git
cd Savely
```

Using a PostgreSQL administrator connection, create a local application role and database. Replace the example password with your own local value.

```sql
CREATE ROLE savely_app LOGIN PASSWORD 'replace-with-local-password';
CREATE DATABASE savely OWNER savely_app;
```

The default database address is `127.0.0.1:5432`. Flyway creates the tables when the backend starts; you do not need to run the migration files manually.

### 2. Start the backend

From the repository root, in **PowerShell**:

```powershell
cd backend
$env:SAVELY_DB_PASSWORD = 'replace-with-local-password'
.\mvnw.cmd spring-boot:run
```

Or in **macOS / Linux**:

```sh
cd backend
export SAVELY_DB_PASSWORD='replace-with-local-password'
sh ./mvnw spring-boot:run
```

The API runs at `http://localhost:8080` by default. Check `GET /api/health` to confirm the HTTP service responds. This endpoint returns a static service status rather than a database readiness check.

### 3. Try a payment intent

This PowerShell example creates a user, then sends the same payment request twice to demonstrate a retry. Both payment responses should contain the same intent ID.

```powershell
$user = Invoke-RestMethod -Uri 'http://localhost:8080/api/users' -Method Post -ContentType 'application/json' -Body '{"displayName":"Alex"}'
$request = @{
    Uri = 'http://localhost:8080/api/payment-intents'
    Method = 'Post'
    ContentType = 'application/json'
    Headers = @{ 'Idempotency-Key' = [guid]::NewGuid().ToString() }
    Body = (@{ amount = 20.00; currency = 'SGD'; userId = $user.id } | ConvertTo-Json)
}
$intent = Invoke-RestMethod @request
$retry = Invoke-RestMethod @request
$intent
$retry
Invoke-RestMethod "http://localhost:8080/api/payment-intents/$($intent.id)"
```

With **curl**, first create a user through `POST /api/users` with `{"displayName":"Alex"}`. Replace `YOUR_USER_UUID` below with the returned ID, then run this command twice with the same key and body:

```sh
curl -i http://localhost:8080/api/payment-intents \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: learning-retries-001' \
  -d '{"amount":20.00,"currency":"SGD","userId":"YOUR_USER_UUID"}'
```

Then change the amount while keeping that key to see a `409` conflict. Changing the owner with the same key also conflicts. Use a fresh key for a new operation. Keys are currently global across the application and have no expiry.

### 4. Start the mobile demo (optional)

In a second terminal, from the repository root:

```sh
cd mobile
npm ci
```

Create `mobile/.env.local` with an address your emulator or device can reach:

```dotenv
EXPO_PUBLIC_API_URL=http://localhost:8080
```

Use `http://10.0.2.2:8080` for the Android emulator, or your computer's LAN IP for a physical device on the same network. `localhost` works for an iOS simulator on the backend host. Allow local device access through your firewall if needed.

Run `npm start`, then open the demo in a compatible Expo client or simulator. Restart Expo after changing the environment file. `EXPO_PUBLIC_` values are included in the client bundle, so this URL must contain no secrets.

The health-check screen works with the current API. The payment form still needs to submit an existing user's `userId`; until updated, its payment requests return `400`.

## API at a glance

| Method | Route | Purpose |
| --- | --- | --- |
| `GET` | `/api/health` | Return the service name and status. |
| `POST` | `/api/payment-intents` | Create an intent; optionally send `Idempotency-Key`. |
| `GET` | `/api/payment-intents/{id}` | Retrieve an intent, or return `404` if it does not exist. |
| `POST` | `/api/users` | Create a user with `{"displayName":"Alex"}`. |

Intent creation requires an existing user's UUID in `userId` and accepts amounts from `0.01` to `999999999999.99`, with at most two decimal places, and currency `SGD`. Missing user IDs return `400`; unknown users return `404` with code `USER_NOT_FOUND`. An idempotency key must be non-blank and at most 128 characters. Successful creates, including matching keyed retries for the same owner, currently return `201`.

## Learn by contributing

Start with a small question: can the documentation explain a failure more clearly? Can a test demonstrate an edge case? Can the client make a retry safer?

Possible next steps include authenticated ownership, client-side user selection and idempotency keys, a simulated authorization lifecycle, and spending-limit rules. These are **areas to discuss**, rather than implemented features or committed delivery dates.

Read [CONTRIBUTING.md](CONTRIBUTING.md) for setup, test commands, starter ideas, and the pull request workflow. Use [issues](https://github.com/Ch3ngK/Savely/issues) to ask questions, report bugs, or propose a change.

## Find your way around

```text
Savely/
├── backend/                 Spring Boot API, Maven wrapper, and tests
│   └── src/main/resources/db/migration/
│                            Versioned Flyway SQL migrations
├── mobile/                  Expo / React Native demo
├── docs/architecture.md     Request flow, retry behavior, and design tradeoffs
└── CONTRIBUTING.md          How to participate and verify a change
```
