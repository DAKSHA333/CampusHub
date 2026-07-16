CREATE TABLE notes (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description VARCHAR(1000),
    course_id BIGINT NOT NULL,
    uploader_id BIGINT NOT NULL,
    file_url VARCHAR(1000) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(150) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    download_count BIGINT NOT NULL DEFAULT 0,
    average_rating NUMERIC(3, 2) NOT NULL DEFAULT 0,
    rating_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notes_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE RESTRICT,
    CONSTRAINT fk_notes_uploader FOREIGN KEY (uploader_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_notes_status CHECK (status IN ('ACTIVE', 'REMOVED')),
    CONSTRAINT chk_notes_file_size CHECK (file_size_bytes > 0),
    CONSTRAINT chk_notes_download_count CHECK (download_count >= 0),
    CONSTRAINT chk_notes_average_rating CHECK (average_rating >= 0 AND average_rating <= 5),
    CONSTRAINT chk_notes_rating_count CHECK (rating_count >= 0)
);

CREATE TABLE note_ratings (
    id BIGSERIAL PRIMARY KEY,
    note_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_note_ratings_note FOREIGN KEY (note_id) REFERENCES notes (id) ON DELETE CASCADE,
    CONSTRAINT fk_note_ratings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_note_ratings_note_user UNIQUE (note_id, user_id),
    CONSTRAINT chk_note_ratings_rating CHECK (rating BETWEEN 1 AND 5)
);

CREATE TABLE note_downloads (
    id BIGSERIAL PRIMARY KEY,
    note_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    downloaded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_note_downloads_note FOREIGN KEY (note_id) REFERENCES notes (id) ON DELETE CASCADE,
    CONSTRAINT fk_note_downloads_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE events (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    location VARCHAR(200) NOT NULL,
    starts_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at TIMESTAMP WITH TIME ZONE NOT NULL,
    capacity INTEGER,
    organizer_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_events_organizer FOREIGN KEY (organizer_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_events_status CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED')),
    CONSTRAINT chk_events_time_range CHECK (ends_at > starts_at),
    CONSTRAINT chk_events_capacity CHECK (capacity IS NULL OR capacity > 0)
);

CREATE TABLE event_rsvps (
    id BIGSERIAL PRIMARY KEY,
    event_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'GOING',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_event_rsvps_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
    CONSTRAINT fk_event_rsvps_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_event_rsvps_event_user UNIQUE (event_id, user_id),
    CONSTRAINT chk_event_rsvps_status CHECK (status IN ('GOING', 'CANCELLED'))
);

CREATE TABLE marketplace_listings (
    id BIGSERIAL PRIMARY KEY,
    seller_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(30) NOT NULL,
    price NUMERIC(12, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    condition VARCHAR(30) NOT NULL,
    location VARCHAR(150),
    contact_method VARCHAR(30) NOT NULL,
    contact_value VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_marketplace_listings_seller FOREIGN KEY (seller_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_marketplace_listing_category CHECK (category IN ('BOOKS', 'ELECTRONICS', 'STATIONERY', 'FURNITURE', 'CLOTHING', 'SPORTS', 'OTHER')),
    CONSTRAINT chk_marketplace_listing_price CHECK (price >= 0),
    CONSTRAINT chk_marketplace_listing_condition CHECK (condition IN ('NEW', 'LIKE_NEW', 'GOOD', 'FAIR', 'POOR')),
    CONSTRAINT chk_marketplace_listing_contact CHECK (contact_method IN ('EMAIL', 'PHONE', 'IN_APP')),
    CONSTRAINT chk_marketplace_listing_status CHECK (status IN ('ACTIVE', 'SOLD', 'CLOSED', 'REMOVED'))
);

CREATE TABLE marketplace_listing_images (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL,
    image_url VARCHAR(1000) NOT NULL,
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_marketplace_listing_images_listing FOREIGN KEY (listing_id) REFERENCES marketplace_listings (id) ON DELETE CASCADE,
    CONSTRAINT chk_marketplace_listing_images_order CHECK (display_order >= 0)
);

CREATE TABLE marketplace_favorites (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_marketplace_favorites_listing FOREIGN KEY (listing_id) REFERENCES marketplace_listings (id) ON DELETE CASCADE,
    CONSTRAINT fk_marketplace_favorites_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_marketplace_favorites_listing_user UNIQUE (listing_id, user_id)
);

CREATE TABLE feature_flags (
    id BIGSERIAL PRIMARY KEY,
    flag_key VARCHAR(80) NOT NULL UNIQUE,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    public_flag BOOLEAN NOT NULL DEFAULT TRUE,
    description VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_notes_course_id ON notes (course_id);
CREATE INDEX idx_notes_uploader_id ON notes (uploader_id);
CREATE INDEX idx_notes_status ON notes (status);
CREATE INDEX idx_note_ratings_note_id ON note_ratings (note_id);
CREATE INDEX idx_note_downloads_note_id ON note_downloads (note_id);
CREATE INDEX idx_note_downloads_user_id ON note_downloads (user_id);

CREATE INDEX idx_events_starts_at ON events (starts_at);
CREATE INDEX idx_events_status ON events (status);
CREATE INDEX idx_events_organizer_id ON events (organizer_id);
CREATE INDEX idx_event_rsvps_event_id ON event_rsvps (event_id);
CREATE INDEX idx_event_rsvps_user_id ON event_rsvps (user_id);
CREATE INDEX idx_event_rsvps_status ON event_rsvps (status);

CREATE INDEX idx_marketplace_listings_seller_id ON marketplace_listings (seller_id);
CREATE INDEX idx_marketplace_listings_category ON marketplace_listings (category);
CREATE INDEX idx_marketplace_listings_condition ON marketplace_listings (condition);
CREATE INDEX idx_marketplace_listings_status ON marketplace_listings (status);
CREATE INDEX idx_marketplace_listings_created_at ON marketplace_listings (created_at);
CREATE INDEX idx_marketplace_listing_images_listing_id ON marketplace_listing_images (listing_id);
CREATE INDEX idx_marketplace_favorites_listing_id ON marketplace_favorites (listing_id);
CREATE INDEX idx_marketplace_favorites_user_id ON marketplace_favorites (user_id);

INSERT INTO feature_flags (flag_key, enabled, public_flag, description) VALUES
    ('notes', TRUE, TRUE, 'Notes repository'),
    ('events', TRUE, TRUE, 'Campus events and RSVP'),
    ('marketplace', TRUE, TRUE, 'Student marketplace'),
    ('community', FALSE, TRUE, 'Community module'),
    ('confessions', FALSE, TRUE, 'Anonymous confessions'),
    ('resume-builder', FALSE, TRUE, 'Resume builder'),
    ('lost-and-found', FALSE, TRUE, 'Lost and found'),
    ('ai-summaries', FALSE, TRUE, 'AI summaries'),
    ('semantic-search', FALSE, TRUE, 'Semantic search'),
    ('notifications', FALSE, TRUE, 'Notifications');
