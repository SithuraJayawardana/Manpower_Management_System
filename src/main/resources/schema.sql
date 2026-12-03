-- ==============================================================================
-- Manpower Management System - Database Schema
-- Relational schema; see normalization documentation
-- MySQL 8.0.16+ required for enforced CHECK constraints
-- ==============================================================================

-- 1. Users Table (Authentication & User Roles)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL, -- ADMIN, WORKER, COMPANY
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN','WORKER','COMPANY'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 2. Client Organizations Table
CREATE TABLE IF NOT EXISTS client_organizations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    CONSTRAINT fk_client_organizations_user FOREIGN KEY (user_id) REFERENCES users(id),
    org_name VARCHAR(120) NOT NULL,
    contact_person VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    address TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 3. Skills Catalog Table
CREATE TABLE IF NOT EXISTS skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    skill_name VARCHAR(50) NOT NULL UNIQUE,
    category VARCHAR(50),
    description VARCHAR(255),
    standard_daily_rate DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    CONSTRAINT ck_skills_rate CHECK (standard_daily_rate >= 0)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 4. Labourers Table
CREATE TABLE IF NOT EXISTS labourers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    CONSTRAINT fk_labourers_user FOREIGN KEY (user_id) REFERENCES users(id),
    nic_or_id VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    address TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE', -- AVAILABLE, ASSIGNED, INACTIVE
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_labourers_status CHECK (status IN ('AVAILABLE','ASSIGNED','INACTIVE'))
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 5. Labourer Skills Bridge Table (Resolves M:N relationship to satisfy 3NF)
CREATE TABLE IF NOT EXISTS labourer_skills (
    labourer_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    proficiency_level VARCHAR(20) DEFAULT 'STANDARD', -- BEGINNER, STANDARD, EXPERT
    PRIMARY KEY (labourer_id, skill_id),
    CONSTRAINT fk_ls_labourer FOREIGN KEY (labourer_id) REFERENCES labourers(id) ON DELETE CASCADE,
    CONSTRAINT fk_ls_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 6. Requisitions Table (Manpower Requests from Client Organizations)
CREATE TABLE IF NOT EXISTS requisitions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    required_count INT NOT NULL,
    offered_daily_rate DECIMAL(10, 2) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN', -- OPEN, PARTIALLY_FILLED, FULFILLED, CANCELLED
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_req_count CHECK (required_count BETWEEN 1 AND 10000),
    CONSTRAINT ck_req_rate CHECK (offered_daily_rate > 0),
    CONSTRAINT ck_req_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_req_status CHECK (status IN ('OPEN','PARTIALLY_FILLED','FULFILLED','CANCELLED')),
    CONSTRAINT fk_req_org FOREIGN KEY (organization_id) REFERENCES client_organizations(id) ON DELETE RESTRICT,
    CONSTRAINT fk_req_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 7. Placements Table (Assigning a Labourer to fulfill a Requisition)
CREATE TABLE IF NOT EXISTS placements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requisition_id BIGINT NOT NULL,
    labourer_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    agreed_daily_wage DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, COMPLETED, TERMINATED
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_placement_dates CHECK (end_date >= start_date),
    CONSTRAINT ck_placement_wage CHECK (agreed_daily_wage > 0),
    CONSTRAINT ck_placement_status CHECK (status IN ('ACTIVE','COMPLETED','TERMINATED')),
    CONSTRAINT fk_placement_req FOREIGN KEY (requisition_id) REFERENCES requisitions(id) ON DELETE RESTRICT,
    CONSTRAINT fk_placement_labourer FOREIGN KEY (labourer_id) REFERENCES labourers(id) ON DELETE RESTRICT
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 8. Attendance Logs Table (Tracking Daily Work & Billing per Placement)
CREATE TABLE IF NOT EXISTS attendance_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    placement_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PRESENT', -- PRESENT, ABSENT, HALF_DAY
    hours_worked DECIMAL(4, 1) NOT NULL DEFAULT 8.0,
    remarks VARCHAR(255),
    logged_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_att_status CHECK (status IN ('PRESENT','HALF_DAY','ABSENT')),
    CONSTRAINT ck_att_hours CHECK (hours_worked BETWEEN 0 AND 24),
    CONSTRAINT ck_att_status_hours CHECK ((status = 'ABSENT' AND hours_worked = 0) OR (status IN ('PRESENT','HALF_DAY') AND hours_worked > 0)),
    CONSTRAINT fk_att_placement FOREIGN KEY (placement_id) REFERENCES placements(id) ON DELETE CASCADE,
    CONSTRAINT uq_placement_date UNIQUE (placement_id, work_date)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- 9. Job Applications (one application per job and worker)
CREATE TABLE IF NOT EXISTS applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    requisition_id BIGINT NOT NULL,
    labourer_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    source VARCHAR(20) NOT NULL DEFAULT 'WORKER',
    message VARCHAR(500),
    created_at DATETIME NOT NULL,
    decided_at DATETIME,
    CONSTRAINT ck_application_source_status CHECK ((source = 'WORKER' AND status IN ('PENDING','ACCEPTED','REJECTED','WITHDRAWN')) OR (source = 'COMPANY' AND status IN ('INVITED','ACCEPTED','DECLINED','CANCELLED'))),
    CONSTRAINT uq_application_job_worker UNIQUE (requisition_id,labourer_id),
    CONSTRAINT fk_application_job FOREIGN KEY (requisition_id) REFERENCES requisitions(id),
    CONSTRAINT fk_application_worker FOREIGN KEY (labourer_id) REFERENCES labourers(id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;
