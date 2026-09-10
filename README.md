# Selvora — Personal Finance Tracker (Backend)

A production-quality Spring Boot backend that tracks your complete financial picture: liquid accounts, investments, loans, goals, and recurring events — all built on double-entry bookkeeping.

## What It Does

| Feature | Description |
|---|---|
| **Double-entry Ledger** | Every rupee moves through debit/credit entries; balances are always derived, never stored |
| **Investment Portfolio** | Track mutual funds, equities, ETFs, gold, FDs; auto-fetch MF NAVs from mfapi.in and equity/ETF/gold prices from Yahoo Finance |
| **Loan Amortization** | Full EMI schedule generated at loan creation; track payments and outstanding principal |
| **Goal Tracking** | Link investment assets or bank accounts to goals; see live progress percentage |
| **Analytics** | Enhanced net worth (ledger + investments), cash flow by category, loan balance curves |
| **Recurring Events** | SIP/EMI/premium reminders with `@Scheduled` auto-advance and email notifications |
| **Outbox Notifications** | Transactional outbox pattern — events written in the same DB transaction, dispatched by a poller |

## Tech Stack

- **Java 21** / **Spring Boot 3.4**
- **PostgreSQL 16** with **Flyway** migrations (9 versions)
- **Spring Security** — stateless JWT (HS512), BCrypt passwords
- **Springdoc OpenAPI** — Swagger UI at `/swagger-ui.html`
- **Testcontainers** — integration tests against a real PostgreSQL container

## Quick Start

```bash
# 1. Start PostgreSQL
docker compose up postgres -d

# 2. Run the app (Flyway migrates automatically)
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# App: http://localhost:8080
# Health: http://localhost:8080/actuator/health
# Swagger: http://localhost:8080/swagger-ui.html
```

## Environment Variables

| Variable | Required | Description |
|---|---|---|
| `APP_JWT_SECRET` | Yes | HS512 key — must be at least 64 characters |
| `APP_JWT_EXPIRATION` | No | Token TTL in ms (default 86400000 = 24 h) |
| `DB_HOST` | Yes | PostgreSQL host |
| `DB_PORT` | Yes | PostgreSQL port |
| `DB_NAME` | Yes | Database name |
| `DB_USER` | Yes | DB username |
| `DB_PASSWORD` | Yes | DB password |
| `APP_MAIL_ENABLED` | No | `true` to send real emails (default `false`) |
| `APP_MAIL_HOST` | If mail on | SMTP host |
| `APP_MAIL_PORT` | If mail on | SMTP port (default `587`) |
| `APP_MAIL_USERNAME` | If mail on | SMTP username |
| `APP_MAIL_PASSWORD` | If mail on | SMTP password / API key |
| `APP_CORS_ALLOWED_ORIGINS` | No | Comma-separated allowed origins for `/api/**` (default `*`) |

## API Overview

| Domain | Base Path |
|---|---|
| Auth | `POST /api/v1/auth/register`, `POST /api/v1/auth/login` |
| Ledger | `/api/v1/ledger` — accounts, transactions, net worth |
| Investments | `/api/v1/investments` — assets, lots, prices, portfolio |
| Loans | `/api/v1/loans` — create, schedule, payments, close |
| Goals | `/api/v1/goals` — create, link assets/accounts, progress |
| Analytics | `/api/v1/analytics` — net worth, cash flow, loan curves |
| Recurring | `/api/v1/recurring` — SIP/EMI/premium event management |

All protected endpoints require `Authorization: Bearer <token>`. See `ONBOARDING.md` for full request/response shapes or browse the live Swagger UI.

## Running Tests

```bash
mvn test
```

- **Unit tests**: `LedgerServiceTest` (6), `AuthServiceTest` (6) — Mockito, no DB
- **Integration test**: `LedgerIntegrationTest` (1) — full HTTP flow, real PostgreSQL via Testcontainers

## Architecture

Layered package design: `domain` (entities + repos) → `application` (services) → `presentation` (controllers + DTOs) → `infrastructure` (security, config, exceptions). See `TECHNICAL.md` for design decisions and `ONBOARDING.md` for frontend integration notes.