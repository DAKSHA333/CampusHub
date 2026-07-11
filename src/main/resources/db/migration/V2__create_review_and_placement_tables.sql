CREATE TABLE professors (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    department VARCHAR(100) NOT NULL,
    designation VARCHAR(100),
    email VARCHAR(255) UNIQUE,
    bio TEXT,
    average_rating NUMERIC(3, 2) NOT NULL DEFAULT 0,
    review_count INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_professors_average_rating CHECK (average_rating >= 0 AND average_rating <= 5),
    CONSTRAINT chk_professors_review_count CHECK (review_count >= 0)
);

CREATE TABLE courses (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    title VARCHAR(150) NOT NULL,
    department VARCHAR(100) NOT NULL,
    credits INTEGER,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_courses_credits CHECK (credits IS NULL OR (credits >= 0 AND credits <= 10))
);

CREATE TABLE professor_courses (
    id BIGSERIAL PRIMARY KEY,
    professor_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    semester VARCHAR(50) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_professor_courses_professor FOREIGN KEY (professor_id) REFERENCES professors (id) ON DELETE CASCADE,
    CONSTRAINT fk_professor_courses_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT uk_professor_courses_professor_course_semester UNIQUE (professor_id, course_id, semester)
);

CREATE TABLE reviews (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    professor_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    semester VARCHAR(50) NOT NULL,
    rating INTEGER NOT NULL,
    difficulty INTEGER,
    title VARCHAR(150),
    content TEXT NOT NULL,
    anonymous BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'APPROVED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_professor FOREIGN KEY (professor_id) REFERENCES professors (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE CASCADE,
    CONSTRAINT chk_reviews_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT chk_reviews_difficulty CHECK (difficulty IS NULL OR difficulty BETWEEN 1 AND 5),
    CONSTRAINT chk_reviews_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'HIDDEN')),
    CONSTRAINT uk_reviews_user_professor_course_semester UNIQUE (user_id, professor_id, course_id, semester)
);

CREATE TABLE companies (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    website VARCHAR(500),
    industry VARCHAR(100),
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE placement_entries (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    company_id BIGINT NOT NULL,
    entry_type VARCHAR(30) NOT NULL,
    role VARCHAR(150) NOT NULL,
    graduation_year INTEGER,
    difficulty INTEGER,
    title VARCHAR(150) NOT NULL,
    content TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'APPROVED',
    helpful_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_placement_entries_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_placement_entries_company FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE CASCADE,
    CONSTRAINT chk_placement_entries_type CHECK (entry_type IN ('OA', 'INTERVIEW', 'EXPERIENCE')),
    CONSTRAINT chk_placement_entries_year CHECK (graduation_year IS NULL OR graduation_year BETWEEN 2000 AND 2100),
    CONSTRAINT chk_placement_entries_difficulty CHECK (difficulty IS NULL OR difficulty BETWEEN 1 AND 5),
    CONSTRAINT chk_placement_entries_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'HIDDEN')),
    CONSTRAINT chk_placement_entries_helpful_count CHECK (helpful_count >= 0)
);

CREATE TABLE helpful_votes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    placement_entry_id BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_helpful_votes_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_helpful_votes_placement_entry FOREIGN KEY (placement_entry_id) REFERENCES placement_entries (id) ON DELETE CASCADE,
    CONSTRAINT uk_helpful_votes_user_placement_entry UNIQUE (user_id, placement_entry_id)
);

CREATE TABLE reports (
    id BIGSERIAL PRIMARY KEY,
    reporter_user_id BIGINT NOT NULL,
    target_type VARCHAR(30) NOT NULL,
    target_id BIGINT NOT NULL,
    reason VARCHAR(100) NOT NULL,
    details TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    resolved_by_user_id BIGINT,
    resolution_note TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT fk_reports_reporter_user FOREIGN KEY (reporter_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reports_resolved_by_user FOREIGN KEY (resolved_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_reports_target_type CHECK (target_type IN ('REVIEW', 'PLACEMENT_ENTRY', 'PROFESSOR', 'COURSE', 'COMPANY', 'USER')),
    CONSTRAINT chk_reports_status CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED', 'REJECTED')),
    CONSTRAINT chk_reports_resolution CHECK (
        (status IN ('OPEN', 'IN_REVIEW') AND resolved_at IS NULL)
        OR (status IN ('RESOLVED', 'REJECTED') AND resolved_at IS NOT NULL)
    )
);

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor_user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    target_type VARCHAR(50) NOT NULL,
    target_id BIGINT,
    metadata JSONB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_logs_actor_user FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_audit_logs_action CHECK (action <> ''),
    CONSTRAINT chk_audit_logs_target_type CHECK (target_type <> '')
);

CREATE INDEX idx_professors_department ON professors (department);
CREATE INDEX idx_professors_active ON professors (active);
CREATE INDEX idx_courses_department ON courses (department);
CREATE INDEX idx_courses_active ON courses (active);
CREATE INDEX idx_professor_courses_course_id ON professor_courses (course_id);
CREATE INDEX idx_professor_courses_professor_id ON professor_courses (professor_id);
CREATE INDEX idx_professor_courses_semester ON professor_courses (semester);

CREATE INDEX idx_reviews_user_id ON reviews (user_id);
CREATE INDEX idx_reviews_professor_id ON reviews (professor_id);
CREATE INDEX idx_reviews_course_id ON reviews (course_id);
CREATE INDEX idx_reviews_status ON reviews (status);
CREATE INDEX idx_reviews_professor_course_status ON reviews (professor_id, course_id, status);
CREATE INDEX idx_reviews_created_at ON reviews (created_at);

CREATE INDEX idx_companies_industry ON companies (industry);
CREATE INDEX idx_companies_active ON companies (active);
CREATE INDEX idx_placement_entries_user_id ON placement_entries (user_id);
CREATE INDEX idx_placement_entries_company_id ON placement_entries (company_id);
CREATE INDEX idx_placement_entries_type ON placement_entries (entry_type);
CREATE INDEX idx_placement_entries_role ON placement_entries (role);
CREATE INDEX idx_placement_entries_graduation_year ON placement_entries (graduation_year);
CREATE INDEX idx_placement_entries_status ON placement_entries (status);
CREATE INDEX idx_placement_entries_company_role_year ON placement_entries (company_id, role, graduation_year);
CREATE INDEX idx_placement_entries_created_at ON placement_entries (created_at);

CREATE INDEX idx_helpful_votes_placement_entry_id ON helpful_votes (placement_entry_id);
CREATE INDEX idx_reports_reporter_user_id ON reports (reporter_user_id);
CREATE INDEX idx_reports_target ON reports (target_type, target_id);
CREATE INDEX idx_reports_status ON reports (status);
CREATE INDEX idx_reports_created_at ON reports (created_at);
CREATE INDEX idx_audit_logs_actor_user_id ON audit_logs (actor_user_id);
CREATE INDEX idx_audit_logs_target ON audit_logs (target_type, target_id);
CREATE INDEX idx_audit_logs_action ON audit_logs (action);
CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at);
