# Selvora Backend — Technical Reference

## Project Overview

Selvora is a personal finance management backend built for the Indian market. It implements double-entry bookkeeping as its financial foundation, layered with investment tracking, loan amortization, goal planning, analytics, and recurring event scheduling.

---

## Tech Stack

| Layer | Technology | Version | Why |
|---|---|---|---|
| Language | Java | 21 | Records, pattern matching, virtual threads ready |
| Framework | Spring Boot | 3.4.x | Production-grade autoconfiguration, security, scheduling |
| ORM | Spring Data JPA + Hibernate | 6.x | Type-safe queries, lazy loading, entity lifecycle |
| Database | PostgreSQL | 16 | ACID transactions, JSONB support, mature ecosystem |
| Migrations | Flyway | 10.x | Versioned, repeatable, auditable schema changes |
| Security | Spring Security (stateless) | 6.x | FilterChain-based JWT auth, no sessions |
| JWT | jjwt (JJWT) | 0.12.x | HS512 signing, claim extraction |
| Password Hashing | BCrypt (spring-security-crypto) | — | Adaptive cost factor, industry standard |
| Validation | Jakarta Validation + Hibernate Validator | — | Declarative `@Valid` at controller boundary |
| Boilerplate | Lombok | — | `@Data`, `@Builder`, `@RequiredArgsConstructor` |
| Observability | Spring Boot Actuator | — | `/actuator/health` for container health checks |
| Build | Maven | 3.9.x | Dependency management, lifecycle plugins |
| Containerization | Docker + Docker Compose | — | Reproducible local dev, production image |
| CI/CD | GitHub Actions | — | `mvn verify` on push/PR, auto-merge to main on success |
| Deployment | Render | — | PaaS with managed PostgreSQL |

---

## Architecture

### Package Structure

```
com.selvora
├── domain/          # Entities + Repositories (JPA, no business logic)
│   ├── ledger/      # Account, Transaction, Entry
│   ├── investment/  # Asset, InvestmentLot, PriceHistory
│   ├── loan/        # Loan, LoanSchedule
│   ├── goal/        # Goal, GoalAssetLink
│   ├── recurring/   # RecurringEvent
│   ├── outbox/      # OutboxEvent (transactional outbox pattern)
│   └── user/        # User
├── application/     # Business logic services
│   ├── auth/        # AuthService
│   ├── ledger/      # LedgerService
│   ├── investment/  # InvestmentService, MfApiPriceFetcherService, PriceScheduler
│   ├── loan/        # LoanService
│   ├── goal/        # GoalService
│   ├── analytics/   # AnalyticsService
│   ├── recurring/   # RecurringEventService
│   └── outbox/      # OutboxEventPublisher, OutboxPoller, EmailNotificationService
├── presentation/    # Controllers + DTOs (request/response only)
│   ├── api/         # REST controllers
│   ├── controller/  # AuthController
│   └── dto/         # Request/response objects
└── infrastructure/  # Cross-cutting concerns
    ├── config/      # SecurityConfig, WebConfig
    ├── exception/   # GlobalExceptionHandler, UnauthorizedException
    ├── repository/  # UserRepository
    └── security/    # JwtTokenProvider, JwtAuthenticationFilter
```

This is a **layered architecture** — domain knows nothing about HTTP, controllers know nothing about persistence.

### Database Schema (9 migrations, V1–V9)

| Migration | Tables Created |
|---|---|
| V1 | `accounts`, `transactions`, `entries` |
| V2 | `users` |
| V3 | Fix `UNIQUE(owner_id, account_number)` on accounts |
| V4 | `assets`, `investment_lots`, `price_history` |
| V5 | `loans`, `loan_schedule` |
| V6 | `goals`, `goal_asset_links` |
| V7 | Widen `goals.category` to `VARCHAR(100)` |
| V8 | `recurring_events` |
| V9 | `outbox_events` (transactional outbox) |

---

## Key Features & Design Decisions

### 1. Double-Entry Bookkeeping (Ledger Engine)

Every financial movement creates two entries — a debit and a credit. A transaction only posts if it is balanced (debits = credits). Account balances are never stored — they are always derived from entries.

```
Net Worth = Σ(ASSET account balances) + Σ(LIABILITY account balances)
          = Σ(debits − credits) for assets   [positive]
          + Σ(debits − credits) for liabilities [negative, since credits > debits]
```

**Why this matters**: It makes the data model tamper-evident and audit-ready. Any inconsistency in the ledger is immediately visible.

**Interview talking point**: Explaining why `debits - credits` gives the correct sign for both asset and liability accounts without special-casing. Computed via a single grouped SQL aggregate (`AccountBalanceCalculator`, batched across accounts) rather than loading entry rows into memory.

### 2. Stateless JWT Authentication

- Spring Security `FilterChain` configured with CSRF disabled, sessions disabled (`STATELESS`)
- `JwtAuthenticationFilter` extends `OncePerRequestFilter` — runs once per request, extracts `userId` from the token's subject claim, sets it as the `Authentication` principal
- All endpoints except `/api/v1/auth/**` require a valid JWT at framework level
- Passwords hashed with BCrypt — only `spring-security-crypto` is used, not the full `spring-boot-starter-security` (intentional — avoids Spring's default form login and user details machinery)

### 3. Amortization Schedule Generator (Loan Engine)

EMI is computed using the standard reducing-balance formula:

```
EMI = P × r × (1+r)^n / ((1+r)^n − 1)
where r = annual_rate / 1200,  n = tenure_months
```

The full schedule (all `n` rows) is generated and persisted at loan creation time. The last installment absorbs rounding differences so the closing balance is exactly zero. This means the schedule is always queryable — no recomputation needed.

### 4. Live Investment Progress (Goal + Analytics Engine)

Goals can be linked to investment assets or ledger accounts. Progress is calculated at read time:

- **Asset link**: `net_units × latest_price` from `price_history`
- **Account link**: `debits − credits` from `entries`

This is a pull-on-read model — no background sync needed. The trade-off is that N+1 queries can occur for users with many goals; this is the primary candidate for caching in a future iteration.

### 5. Price Auto-Fetch (`@Scheduled`)

Two independent `@Scheduled` jobs in `PriceScheduler` keep `price_history` current:

- **MF NAVs** (weekdays, after NAVs publish): calls [mfapi.in](https://mfapi.in) for every MUTUAL_FUND asset with an `mfSchemeCode`. A free public API that serves all Indian mutual fund NAVs.
- **Equity/ETF/gold prices** (weekdays, after NSE close): calls Yahoo Finance for every EQUITY, ETF, or GOLD asset with a `symbol` (e.g. `RELIANCE.NS`, `RELIANCE.BO`).

Both jobs are idempotent — they skip dates already present in `price_history`.

### 6. Recurring Event Scheduler

A second `@Scheduled` job runs daily at 8 AM. For every ACTIVE recurring event whose `nextDueDate` has passed, it advances the date by the event's `frequency` (DAILY/WEEKLY/MONTHLY/QUARTERLY/YEARLY) and auto-completes events that have passed their `endDate`.

### 7. Flexible Goal Categories

Goal categories are free-form strings (not an enum) stored as `VARCHAR(100)`. Eight predefined suggestions are returned by `GET /api/v1/goals/categories`. Any custom category a user creates is appended to that list on subsequent calls — so categories self-document across the user's history.

### 8. Transactional Outbox + Email Notifications

Events such as EMI payments, goal achievement, and recurring reminders are recorded into an `outbox_events` table in the **same transaction** as the triggering write. A `@Scheduled` poller (every 60 s) reads pending events and dispatches email via `JavaMailSender`. Email sending can be disabled via `app.mail.enabled=false` — in that case the event is logged but marked processed. This keeps the write path non-blocking while guaranteeing at-least-once delivery.

### 9. OpenAPI / Swagger UI

Springdoc OpenAPI is wired into the application. The Swagger UI is live at `/swagger-ui.html` and the raw spec at `/api-docs`. Both are permitted without JWT so developers can explore the API interactively. All controllers carry `@Operation` and `@Tag` annotations; the bearer JWT scheme is declared globally on the application class.

### 10. Global Exception Handling

`@RestControllerAdvice` centralises all error responses. Controllers contain no try/catch. Error shapes:

```json
{ "error": "human-readable message" }
```

HTTP codes: 400 for `IllegalArgumentException` + `@Valid` failures, 401 for `UnauthorizedException`, 500 for anything unexpected.

### 11. CORS

Configured in `WebConfig` for all origins on `/api/**` — suitable for the POC phase where both web and mobile clients hit the same API.

---

## API Surface

| Domain | Base Path | Key Endpoints |
|---|---|---|
| Auth | `/api/v1/auth` | `POST /register`, `POST /login` |
| Ledger | `/api/v1/ledger` | Accounts CRUD, Transactions (create/post), Net Worth |
| Investments | `/api/v1/investments` | Assets, Lots, Price history, Portfolio |
| Loans | `/api/v1/loans` | Create + amortization schedule, Payments, Summary, Close |
| Goals | `/api/v1/goals` | Create, Link assets/accounts, Progress, Status, Categories |
| Analytics | `/api/v1/analytics` | Enhanced Net Worth, Cash Flow, Loan Balance Curves |
| Recurring | `/api/v1/recurring` | SIP/EMI/Premium events CRUD, Status management |
| Health | `/actuator/health` | Container health check |

---

## Security Model

- **Authentication**: Bearer JWT in `Authorization` header, signed HS512, 24h expiry
- **Authorization**: Every service method validates `ownerId` — cross-user access throws `UnauthorizedException` (401), not 403, to avoid information leakage
- **Password storage**: BCrypt with default cost factor 10
- **JWT secret**: Minimum 32 characters enforced at startup (throws on boot if misconfigured)
- **Input validation**: `@NotBlank`, `@NotNull`, `@Positive`, `@Email`, `@Size` on all request DTOs

---

## POC Scope — Complete

All eight planned categories are shipped:

| Category | Status |
|---|---|
| Security & Auth (JWT FilterChain) | Done |
| Event-Driven (Transactional Outbox, Email) | Done |
| Investment Engine (Assets, Lots, Prices, Portfolio) | Done |
| Loan Engine (Amortization, EMI, Payments) | Done |
| Goal Engine (Progress, Asset/Account Links) | Done |
| Analytics Engine (Enhanced Net Worth, Cash Flow, Loan Curves) | Done |
| Recurring Events (SIP/EMI reminders, @Scheduled jobs) | Done |
| Testing & Quality (Unit, Integration/Testcontainers, OpenAPI) | Done |

**Potential next iterations:**

| Feature | Notes |
|---|---|
| Budget engine | Monthly budget envelopes, overspend alerts |
| Tax P&L | LTCG/STCG calculation from investment lots |
| Bank statement import | CSV/OFX parsing, auto-categorisation |
| Financial health score | Composite score from debt-to-income, savings rate, etc. |
| Pagination | Cursor or page-based for large transaction/lot lists |
| Rate limiting | Per-user request throttling at the API gateway layer |

---

## Running Locally

```bash
# 1. Start PostgreSQL
docker compose up postgres -d

# 2. Start the app (Flyway runs migrations automatically)
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# App available at http://localhost:8080
# Health check: http://localhost:8080/actuator/health
```

**Required environment variables for production:**

| Variable | Description |
|---|---|
| `APP_JWT_SECRET` | HS512 signing key, **minimum 64 characters** (512-bit key for HS512) |
| `APP_JWT_EXPIRATION` | Token TTL in milliseconds (default: 86400000 = 24h) |
| `DB_HOST` | PostgreSQL host |
| `DB_PORT` | PostgreSQL port |
| `DB_NAME` | Database name |
| `DB_USER` | DB username |
| `DB_PASSWORD` | DB password |
| `APP_MAIL_ENABLED` | `true` to send real emails, `false` (default) to log only |
| `APP_MAIL_HOST` | SMTP host (e.g. `smtp.sendgrid.net`) |
| `APP_MAIL_PORT` | SMTP port (e.g. `587`) |
| `APP_MAIL_USERNAME` | SMTP username |
| `APP_MAIL_PASSWORD` | SMTP password / API key |
| `APP_MAIL_FROM` | From address (default: `noreply@selvora.in`) |
| `APP_CORS_ALLOWED_ORIGINS` | Comma-separated allowed origins for `/api/**` (default `*`) |

**Swagger UI** is available at `/swagger-ui.html` once the app starts. No token is required to browse the spec — use the "Authorize" button to add your Bearer token and try endpoints interactively.
