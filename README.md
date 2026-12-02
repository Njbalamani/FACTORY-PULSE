# 🏭 FactoryPulse

### Smart Manufacturing Execution & Quality Management System

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18.3-61DAFB?logo=react&logoColor=black)](https://react.dev/)
[![Vite](https://img.shields.io/badge/Vite-6-646CFF?logo=vite&logoColor=white)](https://vitejs.dev/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](#-license)
[![Tests](https://img.shields.io/badge/Tests-237%20passing-brightgreen)](#-testing)

**FactoryPulse** is a full-stack Manufacturing Execution System (MES) that unifies production
planning, work-order execution, machine maintenance, quality inspection, inventory, workforce
management, and real-time shop-floor analytics in one platform.

The backend is a Java 21 / Spring Boot REST + WebSocket service secured with JWT and role-based
access control. The frontend is a React 18 + TypeScript single-page application with live charts,
real-time notifications, and a permission-aware UI.

---

## 📑 Table of Contents

- [Overview](#-overview)
- [Key Features](#-key-features)
- [System Architecture](#-system-architecture)
- [Core Workflows](#-core-workflows)
- [Data Model](#-data-model)
- [Tech Stack](#-tech-stack)
- [Repository Structure](#-repository-structure)
- [Prerequisites](#-prerequisites)
- [Quick Start](#-quick-start)
- [Configuration Reference](#-configuration-reference)
- [Demo Accounts](#-demo-accounts)
- [API & Real-Time Channels](#-api--real-time-channels)
- [Testing](#-testing)
- [Build & Deployment](#-build--deployment)
- [Security Notes](#-security-notes)
- [Contributing](#-contributing)
- [License](#-license)

---

## 🔎 Overview

FactoryPulse models the complete manufacturing lifecycle:

1. **Plan** production for products, lines, dates, and shifts.
2. **Execute** work orders and record production, material consumption, and rejects.
3. **Monitor** machines, downtime, and preventive/corrective maintenance.
4. **Inspect** quality against configurable parameters and raise corrective actions.
5. **Analyze** throughput, defect rates, utilization, and downtime in real time.

Every business action is auditable, every notification is pushed over WebSocket, and every
endpoint is protected by granular permissions.

---

## ✨ Key Features

| Module | Capabilities |
| --- | --- |
| **Authentication & Users** | JWT access/refresh tokens, password change, account lock, seeded roles, granular permissions |
| **Production Planning** | Products, production plans, capacity checks, automatic shift schedule generation |
| **Production Lines** | Line CRUD, live production totals, machine status views, active work orders, production logs |
| **Work Orders** | Draft → released → in-progress → completed lifecycle, holds/resume, material allocation & consumption |
| **Machines & Downtime** | Machine registry, status transitions, downtime events with duration tracking |
| **Maintenance** | Preventive/corrective/breakdown orders, assignment, overdue detection, next-service scheduling |
| **Quality** | Quality parameters, inspection scheduling, result recording, pass/fail evaluation, corrective actions |
| **Inventory** | Raw materials, suppliers, stock-in, adjustments, consumption, low-stock alerts |
| **Employees & Shifts** | Departments, employees, shifts, shift schedules, attendance and attendance summaries |
| **Analytics** | Dashboard KPIs, production trends, line/shift KPIs, defect breakdown, machine utilization, monthly reports |
| **Notifications** | Per-user and role-based notifications, unread counts, mark-as-read, live WebSocket delivery |
| **Audit Trail** | Every mutation is recorded with actor, entity, action, and request metadata |
| **Simulation** | Optional telemetry simulator that generates realistic shop-floor activity |

---

## 🏗 System Architecture

```mermaid
flowchart LR
    subgraph Client["Client Tier"]
        UI["React 18 + TypeScript SPA"]
        WS["STOMP / SockJS Client"]
    end

    subgraph Edge["Web Layer"]
        WEB["REST Controllers"]
        SOCK["WebSocket Endpoint /ws"]
        SEC["Spring Security + JWT Filter"]
        CORS["CORS Policy"]
    end

    subgraph Core["Application Tier"]
        SVC["Domain Services"]
        AUDIT["Audit Service"]
        SIM["Telemetry Simulator"]
        JOBS["Scheduled Jobs"]
    end

    subgraph Data["Data Tier"]
        JPA["Spring Data JPA Repositories"]
        PG[("PostgreSQL 16")]
        REDIS[("Redis Cache (optional)")]
        FLY["Flyway Migrations"]
    end

    UI -->|HTTPS JSON| CORS --> SEC --> WEB --> SVC
    WS -->|STOMP| SOCK --> SVC
    SVC --> JPA --> PG
    SVC --> REDIS
    FLY --> PG
    AUDIT --> JPA
    SIM --> SVC
    JOBS --> SVC
    SVC -->|publish events| SOCK
```

### Layered backend design

```mermaid
flowchart TD
    A["Controller<br/>validation + authorization"] --> B["Service<br/>business rules + transactions"]
    B --> C["Repository<br/>Spring Data JPA"]
    C --> D[("PostgreSQL")]
    B --> E["AuditService"]
    B --> F["NotificationService"]
    F --> G["WebSocket Broker"]
    B --> H["DTO mappers"]
    H --> A
```

---

## 🔄 Core Workflows

### Authentication flow

```mermaid
sequenceDiagram
    autonumber
    participant U as User
    participant SPA as React SPA
    participant API as AuthController
    participant AM as AuthenticationManager
    participant JWT as JwtService
    participant DB as Database

    U->>SPA: Enter username & password
    SPA->>API: POST /api/auth/login
    API->>AM: authenticate(credentials)
    AM->>DB: Load user + roles + permissions
    AM-->>API: Authenticated principal
    API->>JWT: Generate access + refresh tokens
    API-->>SPA: AuthResponse (tokens + profile)
    SPA->>API: GET /api/auth/me (Bearer token)
    API-->>SPA: Current user profile
    SPA-->>U: Render permission-aware dashboard
```

### Work-order lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> RELEASED: release
    RELEASED --> IN_PROGRESS: start
    IN_PROGRESS --> ON_HOLD: hold
    ON_HOLD --> IN_PROGRESS: resume
    IN_PROGRESS --> COMPLETED: complete
    RELEASED --> CANCELLED: cancel
    DRAFT --> CANCELLED: cancel
    COMPLETED --> [*]
    CANCELLED --> [*]
```

### Quality inspection flow

```mermaid
flowchart TD
    P["Quality parameter set"] --> S["Schedule inspection"]
    S --> R["Record results per parameter"]
    R --> E{"All parameters within limits?"}
    E -->|Yes| PASS["Inspection PASSED"]
    E -->|No| FAIL["Inspection FAILED"]
    FAIL --> CA["Create corrective action"]
    FAIL --> N["Notify supervisor + quality team"]
    CA --> C["Complete corrective action"]
    PASS --> N2["Notify quality team"]
```

### Real-time production update

```mermaid
sequenceDiagram
    autonumber
    participant OC as Operator / Simulator
    participant API as WorkOrderService
    participant DB as Database
    participant BUS as WebSocket Broker
    participant SPA as Dashboard

    OC->>API: Record production (qty produced / rejected)
    API->>DB: Persist production log + progress
    API->>DB: Consume allocated materials
    API->>BUS: publish /topic/dashboard
    API->>BUS: publish /topic/lines/{lineId}
    API->>BUS: publish /topic/users/{username}/notifications
    BUS-->>SPA: Live KPI, line, and notification updates
```

---

## 🗃 Data Model

```mermaid
erDiagram
    USER ||--o{ EMPLOYEE : "linked to"
    USER }o--o{ ROLE : "assigned"
    ROLE }o--o{ PERMISSION : "grants"
    DEPARTMENT ||--o{ EMPLOYEE : "employs"
    SHIFT ||--o{ EMPLOYEE : "default shift"
    SHIFT ||--o{ SHIFT_SCHEDULE : "scheduled in"
    PRODUCTION_LINE ||--o{ SHIFT_SCHEDULE : "staffed"
    PRODUCTION_LINE ||--o{ MACHINE : "contains"
    PRODUCTION_LINE ||--o{ PRODUCTION_LOG : "produces"
    PRODUCT ||--o{ PRODUCTION_PLAN : "planned"
    PRODUCTION_LINE ||--o{ PRODUCTION_PLAN : "runs"
    PRODUCTION_PLAN ||--o{ PRODUCTION_SCHEDULE : "split into"
    SHIFT ||--o{ PRODUCTION_SCHEDULE : "covers"
    PRODUCTION_SCHEDULE ||--o{ PRODUCTION_LOG : "records"
    WORK_ORDER ||--o{ PRODUCTION_LOG : "fulfilled by"
    WORK_ORDER ||--o{ WORK_ORDER_MATERIAL : "consumes"
    RAW_MATERIAL ||--o{ WORK_ORDER_MATERIAL : "allocated"
    SUPPLIER ||--o{ RAW_MATERIAL : "supplies"
    MACHINE ||--o{ MACHINE_DOWNTIME : "experiences"
    MACHINE ||--o{ MAINTENANCE_ORDER : "serviced by"
    WORK_ORDER ||--o{ INSPECTION : "inspected"
    INSPECTION ||--o{ INSPECTION_RESULT : "has"
    INSPECTION ||--o{ CORRECTIVE_ACTION : "raises"
    USER ||--o{ NOTIFICATION : "receives"
    USER ||--o{ AUDIT_LOG : "acts in"
```

---

## 🧰 Tech Stack

| Layer | Technology |
| --- | --- |
| **Language** | Java 21 |
| **Framework** | Spring Boot 3.4.5 |
| **Web** | Spring MVC, REST, Spring WebSocket (STOMP + SockJS) |
| **Security** | Spring Security, JWT (JJWT 0.12.6), BCrypt |
| **Persistence** | Spring Data JPA, Hibernate 6, Flyway migrations |
| **Database** | PostgreSQL 16 (H2 in-memory for tests) |
| **Cache** | Spring Cache, Redis (optional) |
| **Validation** | Jakarta Bean Validation |
| **API Docs** | SpringDoc OpenAPI / Swagger UI |
| **Observability** | Spring Boot Actuator (health, info, metrics) |
| **Frontend** | React 18, TypeScript 5.6, Vite 6 |
| **UI/Charts** | Recharts, Lucide icons, React Router 6 |
| **Real-time** | @stomp/stompjs, SockJS |
| **HTTP** | Axios |
| **Tests** | JUnit 5, Mockito, AssertJ, Spring Boot Test, H2 |

---

## 🗂 Repository Structure

```text
Factory-Pulse/
├── README.md                  # This document
├── LICENSE                    # MIT license
├── .gitignore
└── Factory-Pulse/             # Application source
    ├── README.md              # Application quickstart
    ├── backend/               # Spring Boot API
    │   ├── pom.xml
    │   └── src/
    │       ├── main/
    │       │   ├── java/com/factorypulse/
    │       │   │   ├── analytics/      audit/       auth/
    │       │   │   ├── common/         employees/   inventory/
    │       │   │   ├── machines/       maintenance/ materials/
    │       │   │   ├── notifications/  production/  productionlines/
    │       │   │   ├── quality/        security/    shifts/
    │       │   │   ├── simulation/     users/       workorders/
    │       │   │   └── FactoryPulseApplication.java
    │       │   └── resources/
    │       │       ├── application.yml
    │       │       ├── application-postgres.yml
    │       │       └── db/migration/V1__init.sql
    │       └── test/               # 237 unit & integration tests
    └── frontend/              # React SPA
        ├── package.json
        ├── vite.config.ts
        └── src/
            ├── api.ts
            ├── auth.tsx
            ├── components/
            └── pages/         # Dashboard, WorkOrders, Machines, ...
```

---

## ✅ Prerequisites

| Tool | Version | Required | Notes |
| --- | --- | --- | --- |
| **JDK** | 21+ | ✅ | The backend targets Java 21 |
| **Maven** | 3.9+ | ✅ | Or use the included Maven wrapper if present |
| **Node.js** | 20+ | ✅ | Required by Vite 6 |
| **npm** | 10+ | ✅ | Ships with Node.js |
| **PostgreSQL** | 14–16 | ✅ | 16 recommended (migration dump is from 16) |
| **Redis** | 7+ | ⚠️ Optional | Only if `CACHE_TYPE=redis` (the default `postgres` profile sets redis) |
| **Git** | 2.30+ | ✅ | To clone the repository |

Verify your toolchain:

```bash
java -version
mvn -version
node -v
npm -v
psql --version
```

---

## 🚀 Quick Start

### 1. Clone the repository

```bash
git clone https://github.com/Njbalamani/FACTORY-PULSE.git
cd FACTORY-PULSE/Factory-Pulse
```

### 2. Create the PostgreSQL database

```sql
CREATE USER factorypulse WITH PASSWORD 'factorypulse';
CREATE DATABASE factorypulse OWNER factorypulse;
GRANT ALL PRIVILEGES ON DATABASE factorypulse TO factorypulse;
```

> The schema is created automatically by **Flyway** on first startup
> (`backend/src/main/resources/db/migration/V1__init.sql`).

### 3. Start the backend

From `Factory-Pulse/backend`:

```bash
# Windows (PowerShell)
$env:SPRING_PROFILES_ACTIVE="postgres"
$env:DB_HOST="localhost"
$env:DB_PORT="5432"
$env:DB_NAME="factorypulse"
$env:DB_USER="factorypulse"
$env:DB_PASSWORD="factorypulse"
$env:JWT_SECRET="replace-with-a-long-random-secret-at-least-32-bytes"
$env:CACHE_TYPE="simple"   # omit if Redis is running
mvn spring-boot:run
```

```bash
# macOS / Linux
export SPRING_PROFILES_ACTIVE=postgres
export DB_HOST=localhost DB_PORT=5432 DB_NAME=factorypulse
export DB_USER=factorypulse DB_PASSWORD=factorypulse
export JWT_SECRET="replace-with-a-long-random-secret-at-least-32-bytes"
export CACHE_TYPE=simple
mvn spring-boot:run
```

Backend runs at **http://localhost:8080**.

### 4. Start the frontend

From `Factory-Pulse/frontend`:

```bash
npm install
cp .env.example .env      # Windows: copy .env.example .env
npm run dev
```

Frontend runs at **http://localhost:5173** and proxies `/api` and `/ws` to the backend.

### 5. Sign in

Open **http://localhost:5173** and use a demo account (see [Demo Accounts](#-demo-accounts)).

> First-run demo data is seeded automatically because `SEED_ENABLED=true` by default.
> Disable it with `SEED_ENABLED=false` for clean production deployments.

---

## ⚙️ Configuration Reference

All settings are environment-overridable.

### Core application

| Variable | Default | Description |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `postgres` | Active Spring profile |
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000,http://127.0.0.1:5173` | Allowed frontend origins |
| `UPLOAD_DIR` | `./uploads` | Upload storage directory |
| `SIMULATION_ENABLED` | `true` | Enable telemetry simulator |
| `SIMULATION_INTERVAL_MS` | `12000` | Simulator tick interval |
| `SIMULATION_MAX_UNITS` | `8` | Max units generated per tick |
| `SEED_ENABLED` | `true` | Seed demo roles/users/data on startup |

### Database & cache

| Variable | Default | Description |
| --- | --- | --- |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `factorypulse` | Database name |
| `DB_USER` | `factorypulse` | Database user |
| `DB_PASSWORD` | `factorypulse` | Database password |
| `DB_POOL_SIZE` | `15` | HikariCP max pool size |
| `JPA_DDL_AUTO` | `validate` | Hibernate schema validation mode |
| `JPA_SHOW_SQL` | `false` | Log SQL statements |
| `FLYWAY_ENABLED` | `true` | Run Flyway migrations |
| `CACHE_TYPE` | `simple` (base) / `redis` (postgres profile) | Cache provider |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `REDIS_PASSWORD` | *(empty)* | Redis password |

### Security

| Variable | Default | Description |
| --- | --- | --- |
| `JWT_SECRET` | dev-only fallback | **Must be changed in production** |
| `JWT_ACCESS_MINUTES` | `60` | Access token lifetime |
| `JWT_REFRESH_DAYS` | `7` | Refresh token lifetime |

### Frontend (`frontend/.env`)

| Variable | Default | Description |
| --- | --- | --- |
| `VITE_API_URL` | `http://localhost:8080/api` | REST API base URL |
| `VITE_WS_URL` | `http://localhost:8080/ws` | WebSocket endpoint |

---

## 👤 Demo Accounts

Seeded automatically when `SEED_ENABLED=true`:

| Username | Password | Role |
| --- | --- | --- |
| `admin` | `Admin@123` | Administrator (all permissions) |
| `manager` | `Manager@123` | Production Manager |
| `supervisor` | `Supervisor@123` | Factory Supervisor |
| `quality` | `Quality@123` | Quality Inspector |
| `maintenance` | `Maintenance@123` | Maintenance Engineer |
| `warehouse` | `Warehouse@123` | Warehouse Manager |
| `operator` | `Operator@123` | Production Operator |

> ⚠️ These credentials are for local demonstration only. Never enable demo seeding in production.

---

## 🔌 API & Real-Time Channels

| Resource | URL |
| --- | --- |
| REST base | `http://localhost:8080/api` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/api-docs` |
| Health check | `http://localhost:8080/actuator/health` |
| WebSocket endpoint | `ws://localhost:8080/ws` (SockJS) |

### Main REST modules

```text
/api/auth            /api/users           /api/roles
/api/employees       /api/departments     /api/shifts
/api/shift-schedules /api/attendance      /api/lines
/api/products        /api/production-plans
/api/production-schedules
/api/work-orders     /api/machines        /api/maintenance
/api/quality         /api/corrective-actions
/api/materials       /api/suppliers       /api/inventory
/api/notifications   /api/audit           /api/analytics
```

### WebSocket topics

| Topic | Purpose |
| --- | --- |
| `/topic/dashboard` | Live dashboard KPI updates |
| `/topic/lines/{lineId}` | Per-line production telemetry |
| `/topic/users/{username}/notifications` | Personal notifications |

---

## 🧪 Testing

The backend ships with a comprehensive test suite covering security, all service layers,
and an end-to-end authentication flow.

```bash
cd Factory-Pulse/backend
mvn test
```

| Metric | Value |
| --- | --- |
| Test classes | **18** |
| Tests | **237** |
| Failures / Errors | **0** |
| Test database | H2 in-memory (`application-test.yml`) |
| Frameworks | JUnit 5, Mockito, AssertJ, Spring Boot Test, MockMvc |

Coverage includes:

- Work-order lifecycle, production recording, material allocation
- Inventory stock-in/adjust/consume and low-stock fan-out
- Quality parameters, inspections, results, corrective actions
- Machine downtime lifecycle, maintenance scheduling, overdue detection
- Shifts, attendance, schedules, employees, departments
- Auth login/refresh/password-change (unit + integration)
- Analytics dashboard, quality reports, utilization, monthly reports
- Notifications, audit trail, user/role management

Frontend type-check and production build:

```bash
cd Factory-Pulse/frontend
npm run typecheck
npm run build
```

---

## 📦 Build & Deployment

### Backend (executable JAR)

```bash
cd Factory-Pulse/backend
mvn clean package
java -jar target/factorypulse.jar
```

### Frontend (static bundle)

```bash
cd Factory-Pulse/frontend
npm ci
npm run build
# deploy the contents of dist/ to any static host (Nginx, Netlify, Vercel, S3 + CDN)
```

### Deployment checklist

- [ ] Set a strong, unique `JWT_SECRET` (≥ 32 bytes)
- [ ] Use a managed PostgreSQL instance and secure credentials
- [ ] Set `SEED_ENABLED=false` and `SIMULATION_ENABLED=false` unless intentionally demoing
- [ ] Configure `CORS_ORIGINS` to your deployed frontend origin
- [ ] Set `CACHE_TYPE=redis` with a managed Redis instance, or use `simple`
- [ ] Serve the frontend over HTTPS and point `VITE_API_URL` / `VITE_WS_URL` at the API
- [ ] Enable database backups and monitor `/actuator/health`

---

## 🔐 Security Notes

- Passwords are hashed with **BCrypt**.
- Access and refresh tokens are signed JWTs with configurable lifetimes.
- Every endpoint is guarded by role/permission checks (`@PreAuthorize`).
- The API records an **audit trail** for mutations and request metadata.
- CORS is restricted to configured origins.
- The default `JWT_SECRET` and seeded demo passwords exist only for local development.

If you discover a security issue, please report it privately to the maintainer rather than opening
a public issue.

---

## 🤝 Contributing

1. Fork the repository and create a feature branch:
   `git checkout -b feature/my-feature`
2. Follow the existing layered architecture (`controller → service → repository`).
3. Add or update tests and run `mvn test` (all 237 must stay green).
4. Run `npm run typecheck` for frontend changes.
5. Commit with a clear message and open a pull request.

---

## 📄 License

This project is licensed under the **MIT License**.

Copyright © 2026 **N J Bala Manikantan**.

See the [LICENSE](LICENSE) file for the full text.

---

## 👨‍💻 Author

**N J Bala Manikantan**

- GitHub: [@Njbalamani](https://github.com/Njbalamani)
- Repository: [FACTORY-PULSE](https://github.com/Njbalamani/FACTORY-PULSE)

<p align="center">
  Built with ❤️ for smarter, safer, and more transparent manufacturing.
</p>
