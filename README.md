# Selvora - Personal Financial Accounting Platform

**Ledger-first personal financial accounting system built with Spring Boot and PostgreSQL**

## Quick Start

### Prerequisites
- Java 21+
- Maven 3.9+
- Docker & Docker Compose
- PostgreSQL 16 (or use Docker)

### Setup

1. **Start Database**
```bash
docker-compose up -d
```

2. **Build Project**
```bash
mvn clean package
```

3. **Run Application**
```bash
mvn spring-boot:run
```

4. **Test API**
```bash
# Create account
curl -X POST http://localhost:8080/api/v1/ledger/accounts \
  -H "X-User-ID: 1" \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "HDFC-001",
    "name": "HDFC Savings",
    "type": "ASSET",
    "subType": "BANK_ACCOUNT",
    "description": "Primary bank account"
  }'

# Get accounts
curl http://localhost:8080/api/v1/ledger/accounts -H "X-User-ID: 1"

# Get net worth
curl http://localhost:8080/api/v1/ledger/net-worth -H "X-User-ID: 1"
```

## Project Structure

```
src/main/java/com/selvora/
├── domain/ledger/         # Entities, Enums, Repositories
├── application/ledger/    # Service Layer
├── presentation/
│   ├── api/              # REST Controllers
│   └── dto/              # Data Transfer Objects
└── SelvoraApplication.java
```

## API Endpoints

### Accounts
- `POST /api/v1/ledger/accounts` - Create account
- `GET /api/v1/ledger/accounts` - List accounts
- `GET /api/v1/ledger/accounts/{id}` - Get account with balance

### Transactions
- `POST /api/v1/ledger/transactions` - Create transaction (DRAFT)
- `GET /api/v1/ledger/transactions/{id}` - Get transaction
- `GET /api/v1/ledger/transactions` - List transactions (with date filter)
- `POST /api/v1/ledger/transactions/{id}/post` - Post transaction

### Analytics
- `GET /api/v1/ledger/net-worth` - Calculate net worth

## Core Concepts

### Double-Entry Bookkeeping
Every transaction must have debits = credits

### Account Balance
Never edited directly - calculated from entries

### Account Types
- ASSET: Bank, Investments, Cash
- LIABILITY: Loans
- EQUITY: Capital
- INCOME: Salary, Dividends
- EXPENSE: Costs

### Transaction Status
- DRAFT: Being prepared
- POSTED: Finalized
- CANCELLED: Archived

## Testing

```bash
mvn test
```

## Environment Variables

```bash
DB_URL=jdbc:postgresql://localhost:5432/selvora
DB_USERNAME=postgres
DB_PASSWORD=postgres
```

## License

MIT
