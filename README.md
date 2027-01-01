# SeatSaver — Hybrid Office Seat Saver Software

Full-stack hybrid office desk booking, floor consolidation, AC/lighting cost optimization, and 30-minute auto-cancel seat release system.

## Tech Stack
- **Frontend (VS Code):** React 19 + Vite + Vanilla CSS
- **Backend (Eclipse):** Java 21 + Spring Boot 3.4 (Spring Web, Data JPA, Spring Security, JWT, Scheduler)
- **Database:** MySQL 8 (default profile) + optional zero-config `h2` profile (MySQL mode)
- **API Testing:** Postman collection & environment included

## Problem & Solution
Companies lease **100 seats** across **4 floors**, but only **50–60 employees** arrive on a typical hybrid day.
- **Employees** book a desk in advance from an interactive floor map and receive a **Desk Number** (e.g., `F1-A04`).
- **30-Minute Auto-Cancel:** A Spring Boot `@Scheduled` job runs every 30 seconds. If an employee doesn't check in within 30 minutes of their booking start time, the seat automatically cancels and frees up for others.
- **Managers** view daily coming counts, a 7-day forecast, smart floor consolidation advice, and toggle entire floors **ON / OFF** to save AC, lighting, and housekeeping costs.
- **Admins** get a monthly **Money-Saved Report** (AC, lights, housekeeping, lease right-sizing, CO₂ saved, seats recovered by auto-cancel) with editable cost rates and CSV export.

## Demo Accounts (Pre-seeded automatically)
| Role | Email | Password |
|------|-------|----------|
| Employee | `employee@seatsaver.in` | `password123` |
| Manager | `manager@seatsaver.in` | `password123` |
| Admin | `admin@seatsaver.in` | `password123` |

---

## Project Structure
```
seatsaver/
├── backend/       # Import into Eclipse as Existing Maven Project
├── frontend/      # Open in VS Code and run npm run dev
├── database/      # seatsaver_mysql.sql (MySQL Workbench schema)
└── postman/       # Ready-to-import Postman collection + environment
```

## 1. MySQL Setup (MySQL Workbench / CLI)
1. Ensure MySQL 8 is running on `localhost:3306`.
2. Optional: run `database/seatsaver_mysql.sql` in MySQL Workbench (Spring Boot will also auto-create the database & tables via `ddl-auto=update`).
3. Update `spring.datasource.username` and `spring.datasource.password` in `backend/src/main/resources/application.properties` if yours differ from `root`/`root`.

## 2. Backend Setup (Eclipse IDE)
1. Open **Eclipse** → **File → Import → Maven → Existing Maven Projects**.
2. Select `seatsaver/backend` and click **Finish**.
3. Wait for Maven dependencies to download.
4. Right-click `SeatSaverApplication.java` → **Run As → Spring Boot App** (or Java Application).
5. Backend runs at `http://localhost:8080` (check `http://localhost:8080/api/health`).

> **No MySQL installed yet?** Run with VM argument `-Dspring.profiles.active=h2` in Eclipse (or `mvn spring-boot:run -Dspring-boot.run.profiles=h2`) to use the built-in MySQL-compatible H2 database immediately.

## 3. Frontend Setup (VS Code)
1. Open `seatsaver/frontend` in **VS Code**.
2. Open the integrated terminal and run:
   ```bash
   npm install
   npm run dev
   ```
3. Open `http://localhost:5173`. Vite proxies `/api` requests automatically to `http://localhost:8080`.

## 4. API Testing (Postman)
1. Open **Postman** → **Import**.
2. Import both files from `seatsaver/postman/`:
   - `SeatSaver_API.postman_collection.json`
   - `SeatSaver_Local.postman_environment.json`
3. Select the **SeatSaver Local (Spring Boot)** environment in the top-right dropdown.
4. Run **1. Authentication → Login as Employee/Manager/Admin** first — the test script automatically stores your JWT in `{{token}}` for all subsequent requests.
