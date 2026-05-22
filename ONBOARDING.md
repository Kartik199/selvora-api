# Selvora — Frontend Onboarding Guide

## What This Is

Selvora is a personal finance backend (Spring Boot + PostgreSQL). This guide is for Claude working on the **frontend** (`selvora-web`, separate repo). Everything you need to call the API is here.

---

## Auth Flow

All protected endpoints require `Authorization: Bearer <token>`.

**Register:**
```
POST /api/v1/auth/register
{ "username": "string", "email": "string", "password": "string (min 6 chars)" }
→ { "userId", "username", "email", "token": null, "message" }
```

**Login:**
```
POST /api/v1/auth/login
{ "username": "string", "password": "string" }
→ { "userId", "username", "email", "token": "<JWT>", "message" }
```

Store the `token` in localStorage or a cookie. Send it as `Authorization: Bearer <token>` on every subsequent request.

---

## Error Format

All errors follow this shape:
```json
{ "error": "human-readable message" }
```
HTTP codes: `400` bad input, `401` auth failure or access denied, `500` unexpected.

---

## API Reference

### Ledger — `/api/v1/ledger`

**Account types:** `ASSET`, `LIABILITY`, `INCOME`, `EXPENSE`, `EQUITY`

**Account sub-types (ASSET):** `BANK_ACCOUNT`, `CASH`, `MUTUAL_FUND`, `EQUITY_STOCK`, `ETF`, `GOLD`, `FIXED_DEPOSIT`, `RECURRING_DEPOSIT`, `GOVERNMENT_SCHEME`, `RETIREMENT_ACCOUNT`

**Account sub-types (LIABILITY):** `HOME_LOAN`, `CAR_LOAN`, `BIKE_LOAN`, `PERSONAL_LOAN`, `CREDIT_CARD`

**Account sub-types (INCOME):** `SALARY_INCOME`, `BONUS_INCOME`, `DIVIDEND_INCOME`, `INTEREST_INCOME`, `GIFT_INCOME`, `OTHER_INCOME`

**Account sub-types (EXPENSE):** `INSURANCE_PREMIUM`, `LOAN_INTEREST`, `MISC_EXPENSE`, `UTILITIES`, `GROCERIES`, `TRANSPORTATION`

```
POST   /api/v1/ledger/accounts          Create account
GET    /api/v1/ledger/accounts          List all accounts (with live balances)
GET    /api/v1/ledger/accounts/{id}     Get account
POST   /api/v1/ledger/transactions      Create transaction (status=DRAFT)
POST   /api/v1/ledger/transactions/{id}/post   Post (finalise) a transaction
GET    /api/v1/ledger/transactions      List transactions (?startDate=&endDate=)
GET    /api/v1/ledger/transactions/{id} Get transaction
GET    /api/v1/ledger/net-worth         { userId, netWorth }
```

**Create transaction body:**
```json
{
  "description": "May salary",
  "transactionDate": "2026-05-01",
  "entries": [
    { "accountId": 1, "type": "DEBIT",  "amount": 100000 },
    { "accountId": 2, "type": "CREDIT", "amount": 100000 }
  ]
}
```
Debits must equal credits or the transaction will be rejected.

---

### Investments — `/api/v1/investments`

**Asset types:** `MUTUAL_FUND`, `EQUITY`, `ETF`, `GOLD`, `FIXED_DEPOSIT`, `RECURRING_DEPOSIT`, `NPS`, `GOVERNMENT_SCHEME`

```
POST   /api/v1/investments/assets           Create asset
GET    /api/v1/investments/assets           List assets
GET    /api/v1/investments/assets/{id}      Get asset
POST   /api/v1/investments/lots             Record lot (BUY or SELL)
GET    /api/v1/investments/lots             List lots (?assetId= optional)
POST   /api/v1/investments/prices           Record price for an asset + date
GET    /api/v1/investments/portfolio        Portfolio with gain/loss per holding
```

**Portfolio response shape:**
```json
{
  "totalInvested": 0.00,
  "totalCurrentValue": 0.00,
  "totalGainLoss": 0.00,
  "totalGainLossPercent": 0.00,
  "holdings": [
    {
      "assetId": 1, "assetName": "...", "assetType": "MUTUAL_FUND",
      "totalUnits": 100.5, "averageCostPerUnit": 65.25,
      "totalInvested": 6557.63,
      "currentPrice": 70.00, "currentPriceDate": "2026-05-20",
      "currentValue": 7035.00, "gainLoss": 477.37, "gainLossPercent": 7.28
    }
  ]
}
```

---

### Loans — `/api/v1/loans`

**Loan types:** `HOME_LOAN`, `CAR_LOAN`, `BIKE_LOAN`, `PERSONAL_LOAN`, `EDUCATION_LOAN`, `GOLD_LOAN`, `OTHER`

```
POST   /api/v1/loans                    Create loan (returns full amortization schedule)
GET    /api/v1/loans                    List loans
GET    /api/v1/loans/{id}               Get loan with schedule
GET    /api/v1/loans/{id}/schedule      Amortization schedule only
POST   /api/v1/loans/{id}/payments      Record EMI payment
GET    /api/v1/loans/{id}/summary       Summary: paid/outstanding/interest
PATCH  /api/v1/loans/{id}/close         Mark loan closed
```

**Schedule row shape:**
```json
{
  "installmentNumber": 1, "dueDate": "2026-02-01",
  "emiAmount": 8721.98, "principalComponent": 8013.65, "interestComponent": 708.33,
  "openingBalance": 100000.00, "closingBalance": 91986.35,
  "status": "PENDING|PAID|OVERDUE", "paidDate": null, "paidAmount": null
}
```

---

### Goals — `/api/v1/goals`

```
GET    /api/v1/goals/categories         Predefined + custom categories used by this user
POST   /api/v1/goals                    Create goal
GET    /api/v1/goals                    List goals (with live progress)
GET    /api/v1/goals/{id}               Get goal with linked resources + progress
POST   /api/v1/goals/{id}/links         Link an asset or account
DELETE /api/v1/goals/{id}/links/{linkId} Remove a link
PATCH  /api/v1/goals/{id}/status?status= ACHIEVED | ABANDONED
```

**Goal response shape:**
```json
{
  "id": 1, "name": "Emergency Fund", "category": "EMERGENCY_FUND",
  "targetAmount": 500000.00, "targetDate": "2027-01-01",
  "status": "IN_PROGRESS", "currentValue": 122750.00, "progressPercent": 24.55,
  "links": [
    { "id": 1, "linkedType": "ACCOUNT", "linkedId": 2, "linkedName": "HDFC Savings", "currentValue": 75000.00 },
    { "id": 2, "linkedType": "ASSET",   "linkedId": 1, "linkedName": "Parag Parikh Flexi Cap", "currentValue": 47750.00 }
  ]
}
```

**Link body:**
```json
{ "linkedType": "ASSET|ACCOUNT", "linkedId": 1, "notes": "optional" }
```

---

### Analytics — `/api/v1/analytics`

```
GET    /api/v1/analytics/net-worth                          Enhanced net worth with investment values
GET    /api/v1/analytics/cash-flow?from=YYYY-MM-DD&to=      Income vs expense for a period
GET    /api/v1/analytics/loan-balances                      Balance curve for all active loans
```

**Net worth response:**
```json
{
  "liquidAssets": 100000.00,
  "investmentValue": 47750.00,
  "totalAssets": 147750.00,
  "totalLiabilities": 20000.00,
  "netWorth": 127750.00,
  "assetAllocation": [
    { "label": "BANK_ACCOUNT", "value": 100000.00, "percent": 67.68 },
    { "label": "MUTUAL_FUND",  "value": 47750.00,  "percent": 32.32 }
  ]
}
```

---

### Recurring Events — `/api/v1/recurring`

**Event types:** `SIP`, `EMI`, `INSURANCE_PREMIUM`, `RECURRING_DEPOSIT`, `SUBSCRIPTION`, `OTHER`

**Frequencies:** `DAILY`, `WEEKLY`, `MONTHLY`, `QUARTERLY`, `YEARLY`

```
POST   /api/v1/recurring                Create recurring event
GET    /api/v1/recurring                List all (sorted by nextDueDate)
GET    /api/v1/recurring/{id}           Get event
PATCH  /api/v1/recurring/{id}/status?status=   ACTIVE | PAUSED | COMPLETED
DELETE /api/v1/recurring/{id}           Delete event
```

---

## Data Relationships (for UI wiring)

```
User
 ├── Accounts (ledger)
 │    └── Entries  ←── Transactions
 ├── Assets (investments)
 │    ├── InvestmentLots
 │    └── PriceHistory
 ├── Loans
 │    └── LoanSchedule (amortization rows)
 ├── Goals
 │    └── GoalAssetLinks → (Asset | Account)
 └── RecurringEvents
```

---

## Swagger UI

A live Swagger UI is available at `/swagger-ui.html` on any running instance (no token required to browse). Click the **Authorize** button at the top right, enter your Bearer token from the login response, and try any endpoint directly from the browser.

The raw OpenAPI spec is at `/api-docs`.

## Backend Repo

Spring Boot 3.4, Java 21, PostgreSQL 16 — full source on GitHub.
