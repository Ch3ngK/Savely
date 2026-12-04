# Contributing to Savely

Savely exists to help aspiring software engineers understand payment infrastructure. Contributions should make the system easier to understand, more correct, or more useful as a learning project.

You are welcome to contribute while you are learning. Questions, documentation improvements, reproducible bug reports, and small tests all count.

## Find a starting point

Read the [README](README.md) and [architecture walkthrough](docs/architecture.md), then follow one feature from its controller to its repository and SQL migration.

| If you enjoy... | A useful contribution could be... |
| --- | --- |
| Writing and teaching | Clarify a concept, improve a setup step, or explain a failure case. |
| Testing | Reproduce a bug or add a meaningful boundary or concurrency case. |
| Mobile development | Improve validation feedback or propose retaining idempotency keys across retries. |
| Backend development | Propose completing user-to-intent linking or designing a simulated payment state transition. |
| Database design | Review constraints or discuss how a future spending-limit check should behave under concurrent requests. |

These are suggestions, not reserved tasks. Check the [issue tracker](https://github.com/Ch3ngK/Savely/issues) for existing work. For a substantial behavior or schema change, open an issue first so the problem, scope, and teaching value can be discussed. Small documentation fixes can go straight to a pull request.

## Set up your environment

Follow [Run it locally](README.md#run-it-locally). Fork the repository if you do not have write access, clone your fork, and create a branch for one focused change:

```sh
git switch -c docs/explain-payment-retries
```

Use a branch name that describes your actual change.

## Verify your change

### Backend

The full test suite uses a separate PostgreSQL database through Spring's `test` profile. Using a PostgreSQL administrator connection, create a dedicated test role and database:

```sql
CREATE ROLE savely_test_app LOGIN PASSWORD 'replace-with-test-password';
CREATE DATABASE savely_test OWNER savely_test_app;
```

From `backend/`, in PowerShell:

```powershell
$env:SAVELY_TEST_DB_PASSWORD = 'replace-with-test-password'
.\mvnw.cmd test
```

Or in macOS / Linux:

```sh
export SAVELY_TEST_DB_PASSWORD='replace-with-test-password'
sh ./mvnw test
```

Tests use `127.0.0.1:5432/savely_test` with role `savely_test_app`. Keep this database separate from your development data. Flyway applies the schema to it automatically.

For a service-only unit-test run without PostgreSQL, use `.\mvnw.cmd "-Dtest=PaymentIntentServiceTests" test` on Windows, or `sh ./mvnw -Dtest=PaymentIntentServiceTests test` on macOS / Linux. This narrower check does not replace database and API tests when behavior depends on them.

Existing tests cover service behavior, API validation and persistence, user creation, and simultaneous matching keyed requests. Add tests when they demonstrate a new behavior or protect against a meaningful regression.

### Mobile

From `mobile/`, install dependencies with `npm ci`, then run:

```sh
npx tsc --noEmit
npm start
```

Check the affected flow on a compatible device or simulator and describe what you tried in the pull request. There is currently no mobile automated test or lint script in `package.json`.

### Documentation

Check relative links and code examples, and preview Markdown on GitHub, including any Mermaid diagrams. For a documentation-only change, runtime tests are usually unnecessary unless the instructions depend on changed application behavior.

## Keep changes understandable

- Keep each pull request focused on one problem and follow the style of the surrounding code.
- Explain payment-related decisions and tradeoffs in plain language. Prefer a small, readable implementation that teaches the concept.
- Preserve the distinction between simulated behavior, implemented features, and future ideas.
- For schema changes, add a new Flyway migration instead of editing a migration that may already have been applied. Update application code and tests together when needed.
- Include request validation, database integrity, and retry/concurrency behavior in your reasoning when they are relevant to a change.
- Commit no credentials, local environment files, database dumps, or real payment data. Use synthetic examples.

## Open a pull request

1. Push your branch to your fork or the repository, as appropriate.
2. Open a pull request against the repository's default branch and link any related issue.
3. Explain the problem, the resulting behavior, and why the change helps users or learners.
4. Describe the checks you ran and their results. Mention any checks you could not run and why.
5. Add screenshots for visible mobile changes, or sample requests and responses for API changes.
6. Respond to review feedback and update documentation when the behavior changes.

A useful description can be as simple as:

```text
Problem: What was confusing, broken, or missing?
Change: What does this contribution improve, and why?
Validation: What did you run or inspect, and what happened?
```

For bug reports, include the steps to reproduce, expected and actual behavior, your environment, and sanitized logs or example requests. For questions, explain what you tried and where your understanding got stuck.

Treat other contributors with patience and respect. Explain the reasoning behind feedback, make room for beginners, and use review as an opportunity to teach and learn.
