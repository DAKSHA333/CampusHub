CREATE TABLE anonymous_sessions (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    display_name VARCHAR(80) NOT NULL UNIQUE,
    avatar_seed VARCHAR(80) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_ip_hash VARCHAR(128),
    user_agent_hash VARCHAR(128),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_anonymous_sessions_status CHECK (status IN ('ACTIVE', 'REVOKED', 'EXPIRED', 'BLOCKED')),
    CONSTRAINT chk_anonymous_sessions_expiry CHECK (expires_at > created_at)
);

CREATE TABLE community_posts (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE,
    anonymous_session_id BIGINT NOT NULL REFERENCES anonymous_sessions(id) ON DELETE RESTRICT,
    post_type VARCHAR(30) NOT NULL,
    title VARCHAR(160) NOT NULL,
    body TEXT NOT NULL,
    status VARCHAR(30) NOT NULL,
    comment_count INTEGER NOT NULL DEFAULT 0,
    vote_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_community_posts_type CHECK (post_type IN ('DISCUSSION', 'QUESTION', 'POLL')),
    CONSTRAINT chk_community_posts_status CHECK (status IN ('ACTIVE', 'DELETED', 'HIDDEN', 'LOCKED')),
    CONSTRAINT chk_community_posts_title_len CHECK (char_length(trim(title)) BETWEEN 5 AND 160),
    CONSTRAINT chk_community_posts_body_len CHECK (char_length(trim(body)) BETWEEN 1 AND 5000),
    CONSTRAINT chk_community_posts_counts CHECK (comment_count >= 0 AND vote_count >= 0)
);

CREATE TABLE community_comments (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE,
    post_id BIGINT NOT NULL REFERENCES community_posts(id) ON DELETE RESTRICT,
    anonymous_session_id BIGINT NOT NULL REFERENCES anonymous_sessions(id) ON DELETE RESTRICT,
    parent_comment_id BIGINT REFERENCES community_comments(id) ON DELETE RESTRICT,
    body TEXT NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_community_comments_status CHECK (status IN ('ACTIVE', 'DELETED', 'HIDDEN')),
    CONSTRAINT chk_community_comments_body_len CHECK (char_length(trim(body)) BETWEEN 1 AND 2000),
    CONSTRAINT chk_community_comments_not_self_parent CHECK (parent_comment_id IS NULL OR parent_comment_id <> id)
);

CREATE TABLE community_poll_options (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE,
    post_id BIGINT NOT NULL REFERENCES community_posts(id) ON DELETE RESTRICT,
    option_text VARCHAR(100) NOT NULL,
    display_order INTEGER NOT NULL,
    vote_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_community_poll_options_text_len CHECK (char_length(trim(option_text)) BETWEEN 1 AND 100),
    CONSTRAINT chk_community_poll_options_order CHECK (display_order >= 0),
    CONSTRAINT chk_community_poll_options_votes CHECK (vote_count >= 0),
    CONSTRAINT uq_community_poll_options_order UNIQUE (post_id, display_order),
    CONSTRAINT uq_community_poll_options_text UNIQUE (post_id, option_text)
);

CREATE TABLE community_poll_votes (
    id BIGSERIAL PRIMARY KEY,
    post_id BIGINT NOT NULL REFERENCES community_posts(id) ON DELETE RESTRICT,
    poll_option_id BIGINT NOT NULL REFERENCES community_poll_options(id) ON DELETE RESTRICT,
    anonymous_session_id BIGINT NOT NULL REFERENCES anonymous_sessions(id) ON DELETE RESTRICT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_community_poll_votes_session UNIQUE (post_id, anonymous_session_id)
);

CREATE TABLE community_reports (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE,
    reporter_anonymous_session_id BIGINT NOT NULL REFERENCES anonymous_sessions(id) ON DELETE RESTRICT,
    target_type VARCHAR(30) NOT NULL,
    target_public_id UUID NOT NULL,
    reason VARCHAR(40) NOT NULL,
    details TEXT,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_community_reports_target_type CHECK (target_type IN ('POST', 'COMMENT')),
    CONSTRAINT chk_community_reports_reason CHECK (reason IN ('SPAM', 'HARASSMENT', 'HATE', 'SEXUAL_CONTENT', 'VIOLENCE', 'PERSONAL_INFORMATION', 'MISINFORMATION', 'OTHER')),
    CONSTRAINT chk_community_reports_status CHECK (status IN ('OPEN', 'REVIEWING', 'RESOLVED', 'DISMISSED')),
    CONSTRAINT chk_community_reports_details_len CHECK (details IS NULL OR char_length(trim(details)) BETWEEN 1 AND 1000),
    CONSTRAINT uq_community_reports_open UNIQUE (reporter_anonymous_session_id, target_type, target_public_id, status)
);

CREATE INDEX idx_anonymous_sessions_token_hash ON anonymous_sessions(token_hash);
CREATE INDEX idx_anonymous_sessions_expires_at ON anonymous_sessions(expires_at);
CREATE INDEX idx_community_posts_created_at ON community_posts(created_at DESC, id DESC);
CREATE INDEX idx_community_posts_status ON community_posts(status);
CREATE INDEX idx_community_posts_type ON community_posts(post_type);
CREATE INDEX idx_community_comments_post ON community_comments(post_id, created_at ASC, id ASC);
CREATE INDEX idx_community_comments_status ON community_comments(status);
CREATE INDEX idx_community_poll_options_post ON community_poll_options(post_id, display_order ASC);
CREATE INDEX idx_community_poll_votes_option ON community_poll_votes(poll_option_id);
CREATE INDEX idx_community_reports_status ON community_reports(status);
CREATE INDEX idx_community_reports_target ON community_reports(target_type, target_public_id);
