# ERP System

Expense, Procurement & People Management System — Phase 1
Anchor customer: Resources and Mining (Pvt) Ltd, Sri Lanka

## Project Structure

```
erp-b/
├── erp-server/          Spring Boot 3.x backend (REST API)
├── erp-client/          React + Vite + TypeScript frontend
├── docs/                Project documentation and spec
├── docker-compose.yml   Local dev services (PostgreSQL 16 + pgAdmin)
└── README.md
```

## Prerequisites

- Java 21 (Temurin 21 recommended)
- Node.js 18+
- Docker Desktop

## Local Development

### 1. Start the database

```bash
docker compose up -d
```

- PostgreSQL: `localhost:5432` (erp_db / erp_user / erp_pass)
- pgAdmin: http://localhost:5050 (admin@erp.local / admin)

### 2. Start the backend

```bash
cd erp-server
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

API available at http://localhost:8080

### 3. Start the frontend

```bash
cd erp-client
npm install
npm run dev
```

Frontend available at http://localhost:3000

## Module Layout (backend)

```
com.erp
├── platform/      Identity, roles/permissions, JWT, approval engine,
│                  notifications, attachments (S3), audit log, config
├── procurement/   Suppliers, purchase requisitions, quotations, POs
├── inventory/     Items, stores, GRN, issue notes, stock ledger
├── finance/       Chart of accounts, petty cash, payables, cash/bank, budgets
└── hr/            Employees, attendance, leave, payroll, payslips
```

Each module follows a strict 5-layer structure:
`api` → `web` → `application` → `domain` → `infrastructure`

Cross-module calls only via published `api` interfaces or Spring Modulith events.
Boundaries are verified automatically in CI (`ModularityTests`).

## Tech Stack

| Layer      | Technology                                    |
|------------|-----------------------------------------------|
| Backend    | Java 21, Spring Boot 3.4, Spring Modulith     |
| Security   | Spring Security, JWT (jjwt 0.12)              |
| Persistence| Spring Data JPA, jOOQ (reports), Flyway       |
| Database   | PostgreSQL 16                                 |
| Reports    | JasperReports (PDF), Apache POI (Excel)       |
| Frontend   | React 18, TypeScript, Vite, Tailwind CSS      |
| UI Data    | TanStack Query, TanStack Table                |
| Charts     | Recharts                                      |
