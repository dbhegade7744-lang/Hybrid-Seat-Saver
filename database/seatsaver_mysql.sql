-- ============================================================================
-- SeatSaver - Hybrid Office Seat Saver Software
-- MySQL 8.x Schema Script (for MySQL Workbench / CLI)
-- NOTE: Spring Boot auto-creates tables (ddl-auto=update) and seeds 100 desks
--       plus realistic attendance history on first start. You can run this
--       script manually beforehand if you want the schema ready in Workbench.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS seatsaver
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE seatsaver;

CREATE TABLE IF NOT EXISTS app_users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('EMPLOYEE', 'MANAGER', 'ADMIN') NOT NULL DEFAULT 'EMPLOYEE',
    department    VARCHAR(80) NOT NULL DEFAULT 'Engineering',
    employee_code VARCHAR(40) NOT NULL,
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS floors (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    floor_number           INT NOT NULL UNIQUE,
    name                   VARCHAR(80) NOT NULL,
    zone_code              VARCHAR(20) NOT NULL,
    description            VARCHAR(160) NOT NULL,
    total_seats            INT NOT NULL,
    ac_cost_per_day        DOUBLE NOT NULL,
    light_cost_per_day     DOUBLE NOT NULL,
    housekeeping_cost_per_day DOUBLE NOT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS desks (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    desk_number VARCHAR(20) NOT NULL UNIQUE,
    floor_id    BIGINT NOT NULL,
    row_index   INT NOT NULL,
    col_index   INT NOT NULL,
    zone_label  VARCHAR(60) NOT NULL,
    amenities   VARCHAR(120) NOT NULL,
    active      TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT fk_desks_floor FOREIGN KEY (floor_id) REFERENCES floors(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bookings (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    desk_id             BIGINT NOT NULL,
    booking_date        DATE NOT NULL,
    start_time          TIME NOT NULL,
    end_time            TIME NOT NULL,
    status              ENUM('BOOKED', 'CHECKED_IN', 'CANCELLED', 'AUTO_CANCELLED', 'COMPLETED') NOT NULL DEFAULT 'BOOKED',
    check_in_time       DATETIME(6) NULL,
    created_at          DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    cancelled_at        DATETIME(6) NULL,
    cancellation_reason VARCHAR(255) NULL,
    INDEX idx_booking_date_status (booking_date, status),
    INDEX idx_booking_user_date (user_id, booking_date),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES app_users(id),
    CONSTRAINT fk_bookings_desk FOREIGN KEY (desk_id) REFERENCES desks(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS floor_plans (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    floor_id        BIGINT NOT NULL,
    plan_date       DATE NOT NULL,
    is_open         TINYINT(1) NOT NULL DEFAULT 1,
    decided_by_name VARCHAR(100) NULL,
    notes           VARCHAR(255) NULL,
    updated_at      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    UNIQUE KEY uk_floor_plan_date (floor_id, plan_date),
    CONSTRAINT fk_floor_plans_floor FOREIGN KEY (floor_id) REFERENCES floors(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cost_configs (
    id                           BIGINT AUTO_INCREMENT PRIMARY KEY,
    currency_symbol              VARCHAR(8) NOT NULL DEFAULT '₹',
    monthly_seat_lease_cost      DOUBLE NOT NULL DEFAULT 4500,
    ac_cost_per_floor_day        DOUBLE NOT NULL DEFAULT 1800,
    light_cost_per_floor_day     DOUBLE NOT NULL DEFAULT 650,
    housekeeping_cost_per_floor_day DOUBLE NOT NULL DEFAULT 450,
    no_show_grace_minutes        INT NOT NULL DEFAULT 30,
    working_days_per_month       INT NOT NULL DEFAULT 22,
    co2_kg_per_floor_day_saved   DOUBLE NOT NULL DEFAULT 18.5
) ENGINE=InnoDB;

-- Helpful verification queries for MySQL Workbench:
-- SELECT f.name, COUNT(d.id) AS seats FROM floors f JOIN desks d ON d.floor_id = f.id GROUP BY f.id;
-- SELECT booking_date, status, COUNT(*) AS cnt FROM bookings GROUP BY booking_date, status ORDER BY booking_date DESC;
-- SELECT plan_date, f.name, is_open, notes FROM floor_plans fp JOIN floors f ON f.id = fp.floor_id ORDER BY plan_date DESC, f.floor_number;
