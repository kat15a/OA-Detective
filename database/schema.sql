-- OA Detective — MySQL 8.0 Database Schema
-- Tracks student online assessment history, forensic mistake classifications, and targeted practice plans.

CREATE DATABASE IF NOT EXISTS oa_detective
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE oa_detective;

CREATE TABLE IF NOT EXISTS students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    target_role VARCHAR(120) NOT NULL DEFAULT 'Software Engineer',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS assessment_submissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    company_tag VARCHAR(100) NOT NULL,
    platform VARCHAR(80) NOT NULL DEFAULT 'HackerRank',
    topic VARCHAR(80) NOT NULL,
    difficulty VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    language VARCHAR(32) NOT NULL,
    problem_statement TEXT NOT NULL,
    constraints_text VARCHAR(500) NOT NULL,
    expected_complexity VARCHAR(64) NOT NULL DEFAULT 'O(n)',
    submitted_code MEDIUMTEXT NOT NULL,
    verdict VARCHAR(40) NOT NULL,
    passed_tests INT NOT NULL DEFAULT 0,
    total_tests INT NOT NULL DEFAULT 15,
    runtime_ms INT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_submission_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    INDEX idx_submission_student_date (student_id, submitted_at DESC),
    INDEX idx_submission_topic (topic),
    INDEX idx_submission_language (language)
);

CREATE TABLE IF NOT EXISTS mistake_analyses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    submission_id BIGINT NOT NULL UNIQUE,
    primary_category ENUM(
        'LOGIC_ERROR',
        'EDGE_CASE',
        'TIME_COMPLEXITY',
        'IMPLEMENTATION_BUG',
        'INCOMPLETE_SOLUTION'
    ) NOT NULL,
    secondary_category ENUM(
        'LOGIC_ERROR',
        'EDGE_CASE',
        'TIME_COMPLEXITY',
        'IMPLEMENTATION_BUG',
        'INCOMPLETE_SOLUTION'
    ) NULL,
    confidence_score DOUBLE NOT NULL DEFAULT 0.85,
    detected_complexity VARCHAR(64) NOT NULL,
    root_cause_summary TEXT NOT NULL,
    line_annotations_json JSON NOT NULL,
    failing_test_cases_json JSON NOT NULL,
    static_signals_json JSON NOT NULL,
    suggested_fix MEDIUMTEXT NOT NULL,
    analysis_source VARCHAR(64) NOT NULL DEFAULT 'AST_STATIC_ENGINE',
    analyzed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_analysis_submission FOREIGN KEY (submission_id) REFERENCES assessment_submissions(id) ON DELETE CASCADE,
    INDEX idx_analysis_primary_category (primary_category)
);

CREATE TABLE IF NOT EXISTS practice_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    focus_summary TEXT NOT NULL,
    total_assessments_analyzed INT NOT NULL DEFAULT 0,
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_plan_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS practice_plan_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    weakness_category ENUM(
        'LOGIC_ERROR',
        'EDGE_CASE',
        'TIME_COMPLEXITY',
        'IMPLEMENTATION_BUG',
        'INCOMPLETE_SOLUTION'
    ) NOT NULL,
    topic VARCHAR(80) NOT NULL,
    priority_rank INT NOT NULL,
    recurrence_count INT NOT NULL DEFAULT 1,
    priority_score DOUBLE NOT NULL DEFAULT 0.0,
    drill_title VARCHAR(200) NOT NULL,
    rationale TEXT NOT NULL,
    checklist_json JSON NOT NULL,
    recommended_problems_json JSON NOT NULL,
    status ENUM('PENDING', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    completed_at TIMESTAMP NULL,
    CONSTRAINT fk_plan_item_plan FOREIGN KEY (plan_id) REFERENCES practice_plans(id) ON DELETE CASCADE,
    INDEX idx_plan_item_rank (plan_id, priority_rank)
);
