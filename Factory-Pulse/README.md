# FactoryPulse — Application Source

Full-stack Manufacturing Execution System: **Spring Boot 3.4.5 / Java 21** backend and
**React 18 / TypeScript / Vite 6** frontend.

> 📘 For the complete project overview, architecture diagrams, data model, and deployment guide,
> see the [root README](../README.md).

---

## 🚀 Quick Start

### Prerequisites

| Tool | Version |
| --- | --- |
| JDK | 21+ |
| Maven | 3.9+ |
| Node.js | 20+ |
| PostgreSQL | 14–16 (16 recommended) |
| Redis | Optional (`CACHE_TYPE=redis`) |

### 1. Database

```sql
CREATE USER factorypulse WITH PASSWORD 'factorypulse';
CREATE DATABASE factorypulse OWNER factorypulse;
GRANT ALL PRIVILEGES ON DATABASE factorypulse TO factorypulse;
```

Flyway creates the schema on first startup from
`backend/src/main/resources/db/migration/V1__init.sql`.

### 2. Backend

```bash
cd backend

# Windows PowerShell
$env:DB_HOST="localhost"; $env:DB_PORT="5432"
$env:DB_NAME="factorypulse"; $env:DB_USER="factorypulse"; $env:DB_PASSWORD="factorypulse"
$env:JWT_SECRET="replace-with-a-long-random-secret-at-least-32-bytes"
$env:CACHE_TYPE="simple"
mvn spring-boot:run
```

```bash
# macOS / Linux
export DB_HOST=localhost DB_PORT=5432 DB_NAME=factorypulse
export DB_USER=factorypulse DB_PASSWORD=factorypulse
export JWT_SECRET="replace-with-a-long-random-secret-at-least-32-bytes"
export CACHE_TYPE=simple
mvn spring-boot:run
```

API: **http://localhost:8080** · Swagger: **http://localhost:8080/swagger-ui.html**

### 3. Frontend

```bash
cd frontend
npm install
cp .env.example .env      # Windows: copy .env.example .env
npm run dev
```

App: **http://localhost:5173** (Vite proxies `/api` and `/ws` to the backend).

### 4. Sign in

| Username | Password | Role |
| --- | --- | --- |
| `admin` | `Admin@123` | Administrator |
| `manager` | `Manager@123` | Production Manager |
| `supervisor` | `Supervisor@123` | Supervisor |
| `quality` | `Quality@123` | Quality Inspector |
| `maintenance` | `Maintenance@123` | Maintenance Engineer |
| `warehouse` | `Warehouse@123` | Warehouse Manager |
| `operator` | `Operator@123` | Operator |

Disable demo data with `SEED_ENABLED=false`.

---

## 🧱 Application Layout

```mermaid
flowchart LR
    SPA["React SPA<br/>Vite :5173"] -->|/api| API["Spring Boot API<br/>:8080"]
    SPA -->|/ws STOMP| WS["WebSocket Broker"]
    API --> DB[("PostgreSQL")]
    API --> CACHE[("Redis (optional)")]
    API --> WS
```

```text
backend/
├── pom.xml
└── src/main/java/com/factorypulse/
    ├── analytics/   audit/        auth/         common/
    ├── employees/   inventory/    machines/     maintenance/
    ├── materials/   notifications/ production/  productionlines/
    ├── quality/     security/     shifts/       simulation/
    ├── users/       workorders/
    └── FactoryPulseApplication.java

frontend/
├── package.json
├── vite.config.ts
└── src/
    ├── api.ts
    ├── auth.tsx
    ├── components/
    └── pages/   # Dashboard, WorkOrders, Machines, Maintenance,
                 # Quality, Inventory, Employees, Analytics,
                 # Notifications, Audit, Profile
```

---

## ⚙️ Environment Variables

| Variable | Default | Description |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `postgres` | Spring profile |
| `SERVER_PORT` | `8080` | API port |
| `DB_HOST` / `DB_PORT` | `localhost` / `5432` | PostgreSQL address |
| `DB_NAME` / `DB_USER` / `DB_PASSWORD` | `factorypulse` | Database credentials |
| `DB_POOL_SIZE` | `15` | Hikari pool size |
| `JPA_DDL_AUTO` | `validate` | Hibernate DDL mode |
| `FLYWAY_ENABLED` | `true` | Run migrations |
| `CACHE_TYPE` | `simple` (`redis` in `postgres` profile) | Cache provider |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Redis address |
| `JWT_SECRET` | dev fallback | **Change in production** |
| `JWT_ACCESS_MINUTES` / `JWT_REFRESH_DAYS` | `60` / `7` | Token lifetimes |
| `CORS_ORIGINS` | `localhost:5173,localhost:3000,127.0.0.1:5173` | Allowed origins |
| `UPLOAD_DIR` | `./uploads` | Upload directory |
| `SIMULATION_ENABLED` | `true` | Telemetry simulator |
| `SIMULATION_INTERVAL_MS` / `SIMULATION_MAX_UNITS` | `12000` / `8` | Simulator tuning |
| `SEED_ENABLED` | `true` | Seed demo data |

Frontend (`frontend/.env`):

| Variable | Default |
| --- | --- |
| `VITE_API_URL` | `http://localhost:8080/api` |
| `VITE_WS_URL` | `http://localhost:8080/ws` |

---

## 🧪 Tests & Build

```bash
# Backend — 237 tests across 18 classes (H2 in-memory)
cd backend
mvn test

# Backend package (target/factorypulse.jar)
mvn clean package

# Frontend type-check + production build (dist/)
cd ../frontend
npm run typecheck
npm run build
```

---

## 🔌 Real-Time Channels

| Channel | Purpose |
| --- | --- |
| `/topic/dashboard` | Live KPI updates |
| `/topic/lines/{lineId}` | Per-line production telemetry |
| `/topic/users/{username}/notifications` | Personal notifications |

---

## 📄 License

MIT © 2026 **N J Bala Manikantan** — see [LICENSE](../LICENSE).
