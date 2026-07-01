-- ============================================================
-- SkillTrack Platform — MySQL Database Schema
-- Run this ONLY if you prefer manual setup over JPA auto-DDL
-- Otherwise, Spring Boot creates tables automatically.
-- ============================================================

CREATE DATABASE IF NOT EXISTS skilltrackdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE skilltrackdb;

-- ─── DEPARTMENTS ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS departments (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    code            VARCHAR(10)  NOT NULL UNIQUE,
    description     TEXT,
    hod_name        VARCHAR(100),
    established_year VARCHAR(50),
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ─── USERS (base account) ────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    role            ENUM('STUDENT','FACULTY','ADMIN') NOT NULL,
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    profile_picture VARCHAR(255),
    phone_number    VARCHAR(15),
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- ─── STUDENTS ────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS students (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id              BIGINT NOT NULL UNIQUE,
    department_id        BIGINT,
    registration_number  VARCHAR(20) UNIQUE,
    batch                VARCHAR(20),
    current_semester     INT,
    cgpa                 DOUBLE,
    linkedin_url         VARCHAR(255),
    github_url           VARCHAR(255),
    resume_url           VARCHAR(255),
    portfolio_url        VARCHAR(255),
    total_xp_points      INT NOT NULL DEFAULT 0,
    streak_days          INT NOT NULL DEFAULT 0,
    global_rank          INT NOT NULL DEFAULT 0,
    placement_readiness  DOUBLE NOT NULL DEFAULT 0,
    skill_score          DOUBLE NOT NULL DEFAULT 0,
    completed_assessments INT NOT NULL DEFAULT 0,
    total_skills_tracked INT NOT NULL DEFAULT 0,
    resume_uploaded      BOOLEAN NOT NULL DEFAULT FALSE,
    linkedin_connected   BOOLEAN NOT NULL DEFAULT FALSE,
    github_connected     BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at           DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)       REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL
);

-- ─── FACULTY ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS faculty (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT NOT NULL UNIQUE,
    department_id BIGINT,
    employee_id   VARCHAR(20) UNIQUE,
    designation   VARCHAR(100),
    specialization VARCHAR(100),
    qualification VARCHAR(100),
    FOREIGN KEY (user_id)       REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL
);

-- ─── SKILLS ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS skills (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    category    ENUM('PROGRAMMING','DATABASE','WEBDEV','DSALGO','SOFTSKILLS','CLOUD','DEVOPS','AI_ML') NOT NULL,
    description TEXT,
    icon        VARCHAR(10),
    color       VARCHAR(50),
    active      BOOLEAN NOT NULL DEFAULT TRUE
);

-- ─── STUDENT SKILLS (Skill Matrix) ───────────────────────────
CREATE TABLE IF NOT EXISTS student_skills (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id          BIGINT NOT NULL,
    skill_id            BIGINT NOT NULL,
    level               ENUM('BEGINNER','INTERMEDIATE','ADVANCED') NOT NULL DEFAULT 'BEGINNER',
    proficiency_score   INT NOT NULL DEFAULT 0,
    progress_percentage INT NOT NULL DEFAULT 0,
    last_assessed       DATETIME,
    assessment_count    INT NOT NULL DEFAULT 0,
    updated_at          DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_student_skill (student_id, skill_id),
    FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    FOREIGN KEY (skill_id)   REFERENCES skills(id)   ON DELETE CASCADE
);

-- ─── BADGES ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS badges (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    icon        VARCHAR(10),
    xp_reward   INT NOT NULL DEFAULT 0,
    category    VARCHAR(50),
    criteria    TEXT,
    rarity      VARCHAR(20)
);

-- ─── STUDENT BADGES (earned) ─────────────────────────────────
CREATE TABLE IF NOT EXISTS student_badges (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    badge_id   BIGINT NOT NULL,
    earned_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_student_badge (student_id, badge_id),
    FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    FOREIGN KEY (badge_id)   REFERENCES badges(id)   ON DELETE CASCADE
);

-- ─── ASSESSMENTS ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS assessments (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    title            VARCHAR(200) NOT NULL,
    description      TEXT,
    type             ENUM('MCQ','CODING','APTITUDE','COMMUNICATION','DEBUGGING','PROJECT') NOT NULL,
    difficulty       ENUM('EASY','MEDIUM','HARD') NOT NULL,
    duration_minutes INT NOT NULL,
    total_marks      INT NOT NULL,
    passing_marks    INT NOT NULL,
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    created_by       BIGINT,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL
);

-- ─── ASSESSMENT ↔ SKILLS (many-to-many) ──────────────────────
CREATE TABLE IF NOT EXISTS assessment_skills (
    assessment_id BIGINT NOT NULL,
    skill_id      BIGINT NOT NULL,
    PRIMARY KEY (assessment_id, skill_id),
    FOREIGN KEY (assessment_id) REFERENCES assessments(id) ON DELETE CASCADE,
    FOREIGN KEY (skill_id)      REFERENCES skills(id)      ON DELETE CASCADE
);

-- ─── QUESTIONS ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS questions (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id   BIGINT NOT NULL,
    question_text   TEXT NOT NULL,
    option_a        VARCHAR(500) NOT NULL,
    option_b        VARCHAR(500) NOT NULL,
    option_c        VARCHAR(500) NOT NULL,
    option_d        VARCHAR(500) NOT NULL,
    correct_option  VARCHAR(1) NOT NULL,
    explanation     TEXT,
    marks           INT NOT NULL DEFAULT 1,
    difficulty      ENUM('EASY','MEDIUM','HARD'),
    FOREIGN KEY (assessment_id) REFERENCES assessments(id) ON DELETE CASCADE
);

-- ─── ASSESSMENT RESULTS ──────────────────────────────────────
CREATE TABLE IF NOT EXISTS assessment_results (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id          BIGINT NOT NULL,
    assessment_id       BIGINT NOT NULL,
    started_at          DATETIME,
    submitted_at        DATETIME,
    score               INT NOT NULL DEFAULT 0,
    total_marks         INT NOT NULL,
    percentage          DOUBLE NOT NULL DEFAULT 0,
    accuracy            DOUBLE NOT NULL DEFAULT 0,
    xp_earned           INT NOT NULL DEFAULT 0,
    time_taken_minutes  INT NOT NULL DEFAULT 0,
    passed              BOOLEAN NOT NULL DEFAULT FALSE,
    answers_json        TEXT,
    created_at          DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id)    REFERENCES students(id)    ON DELETE CASCADE,
    FOREIGN KEY (assessment_id) REFERENCES assessments(id) ON DELETE CASCADE
);

-- ─── NOTIFICATIONS ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS notifications (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    title       VARCHAR(200) NOT NULL,
    message     TEXT NOT NULL,
    type        ENUM('ACHIEVEMENT','ASSESSMENT','SYSTEM','RECOMMENDATION','ANNOUNCEMENT') NOT NULL,
    `read`      BOOLEAN NOT NULL DEFAULT FALSE,
    action_url  VARCHAR(255),
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ─── RECOMMENDATIONS ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS recommendations (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id   BIGINT NOT NULL,
    skill_id     BIGINT,
    type         VARCHAR(30) NOT NULL,
    title        VARCHAR(200) NOT NULL,
    description  TEXT,
    resource_url VARCHAR(255),
    priority     VARCHAR(10) NOT NULL,
    completed    BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    FOREIGN KEY (skill_id)   REFERENCES skills(id)   ON DELETE SET NULL
);

-- ─── USEFUL INDEXES ──────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_users_email        ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role         ON users(role);
CREATE INDEX IF NOT EXISTS idx_students_dept      ON students(department_id);
CREATE INDEX IF NOT EXISTS idx_faculty_dept       ON faculty(department_id);
CREATE INDEX IF NOT EXISTS idx_skills_category    ON skills(category);
CREATE INDEX IF NOT EXISTS idx_results_student    ON assessment_results(student_id);
CREATE INDEX IF NOT EXISTS idx_results_assessment ON assessment_results(assessment_id);
CREATE INDEX IF NOT EXISTS idx_notif_user         ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notif_read         ON notifications(user_id, `read`);
